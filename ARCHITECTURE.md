# Architecture Documentation - Android Focus Lock

This document outlines the architectural patterns, security model, data flow, and background execution mechanisms powering Android Focus Lock.

---

## 1. High-Level System Architecture

Android Focus Lock follows Clean Architecture and MVVM patterns:

```
┌─────────────────────────────────────────────────────────────────┐
│                       Presentation Layer                        │
│    (Jetpack Compose · Material 3 · 10 Screen Composable Views)   │
└───────────────────────────────▲─────────────────────────────────┘
                                │ StateFlow / Events
┌───────────────────────────────┴─────────────────────────────────┐
│                        ViewModel Layer                          │
│   (MainViewModel · AppSelectionViewModel · StatsViewModel)     │
└───────────────────────────────▲─────────────────────────────────┘
                                │
┌───────────────────────────────┴─────────────────────────────────┐
│                         Domain & Engines                        │
│   SessionEngine · RestrictionEngine · AllowlistValidator        │
└───────────────────────────────▲─────────────────────────────────┘
                                │
┌───────────────────────────────┴─────────────────────────────────┐
│                     Data & Platform Layer                       │
│  SessionRepository (Room) · UserPreferences (DataStore)         │
│  DevicePolicyHelper (DPM) · AlarmScheduler (AlarmManager)       │
│  AppDiscoveryRepository (PackageManager)                        │
└─────────────────────────────────────────────────────────────────┘
```

---

## 2. Core Components

### 2.1 Device Policy Controller (DPC)
- **`FocusDeviceAdminReceiver`**: Subclasses `DeviceAdminReceiver`. Registered with `BIND_DEVICE_ADMIN` permission and policy declarations in `res/xml/device_admin_policies.xml`.
- **`DevicePolicyHelper`**:
  - Validates `isDeviceOwnerApp(context.packageName)`.
  - Configures `setLockTaskPackages()` for permitted applications plus the host application.
  - Sets `setLockTaskFeatures()` for system info, global actions, and notifications.
- **`RestrictionEngine`**:
  - Handles privileged entry into Lock Task Mode (`activity.startLockTask()`) and verification (`ActivityManager.getLockTaskModeState() == LOCK_TASK_MODE_LOCKED`).
  - Safely stops Lock Task Mode (`activity.stopLockTask()`) and clears temporary packages without affecting permanent device management.

### 2.2 Application Discovery & Allowlist Validation
- **`AppDiscoveryRepository`**:
  - Queries launcher intents (`Intent.ACTION_MAIN` + `Intent.CATEGORY_LAUNCHER`).
  - Dynamically detects essential applications (Phone, Clock, Messages, Calendar, Contacts, Calculator) using standard Android Intents (`ACTION_DIAL`, `ACTION_SENDTO`, `AlarmClock.ACTION_SHOW_ALARMS`, `CATEGORY_APP_CALENDAR`, etc.) instead of hardcoded OEM package names.
  - Filters out background services and non-launchable packages.
- **`AllowlistValidator`**:
  - Verifies that every requested application is actually installed and has a launchable Activity.
  - Ensures the host application (`tech.sociallink.myphonelock`) is always present in the final allowlist.

### 2.3 Focus Session Engine & Persistence
- **`SessionEngine`**:
  - Coordinates starting, ending, and reconciling focus sessions.
  - Enforces absolute timestamps: `expiryTimestamp = startTimestamp + (durationMinutes * 60 * 1000)`.
- **`FocusLockDatabase` & `SessionDao`**:
  - Room database storing `SessionEntity` records with `Converters` for package lists and status enums.
  - Persists the session **before** hardware restrictions are applied.
- **`UserPreferencesRepository`**:
  - Jetpack DataStore Preferences for user defaults and Lock Task feature flags.

### 2.4 Scheduling & Recovery Architecture
- **`SessionAlarmScheduler`**:
  - Utilizes `AlarmManager.setExactAndAllowWhileIdle()` targeting `SessionExpiryReceiver`.
  - Guarantees execution even when the device enters deep Doze mode.
- **`FocusLockService`**:
  - Foreground Service with persistent low-importance notification (`focus_lock_session_channel`).
  - Displays remaining time in real-time and provides a tap target back to the kiosk launcher.
  - Formatted for Android 14+ with `foregroundServiceType="specialUse"`.
- **`BootCompletedReceiver`**:
  - Triggered upon `ACTION_BOOT_COMPLETED` and `ACTION_LOCKED_BOOT_COMPLETED`.
  - Reconciles session state against current wall-clock time:
    - If expired while powered off: marks `COMPLETED` and clears Lock Task allowlist.
    - If still active: restores Lock Task allowlist, reschedules exact alarm, starts notification service, and launches `MainActivity` to re-enter kiosk mode.

---

## 3. Session Lifecycle State Machine

```mermaid
stateDiagram-v2
    [*] --> IDLE
    
    IDLE --> VALIDATING : Start Session Requested
    
    VALIDATING --> PRE_SAVE : Device Owner & Allowlist Verified
    VALIDATING --> IDLE : Validation Failed / Not DO
    
    PRE_SAVE --> RESTRICTING : Session Saved to Room (ACTIVE)
    
    RESTRICTING --> ACTIVE : DPM Allowlist Set + startLockTask()
    RESTRICTING --> CANCELLED : Lock Task Application Failed
    
    ACTIVE --> EXPIRING : AlarmManager / Ticker Fires (Time Elapsed)
    ACTIVE --> EMERGENCY_LIFT : Emergency Exit Triggered
    ACTIVE --> RECOVERING : Device Reboot
    
    RECOVERING --> ACTIVE : Time Remaining > 0
    RECOVERING --> EXPIRING : Time Remaining <= 0
    
    EXPIRING --> COMPLETED : stopLockTask() + Allowlist Cleared
    EMERGENCY_LIFT --> CANCELLED : stopLockTask() + Allowlist Cleared
    
    COMPLETED --> IDLE : Return to Dashboard
    CANCELLED --> IDLE : Return to Dashboard
```

---

## 4. Cross-Package Launch Model Inside Kiosk

In standard Android kiosk setups, opening a secondary application from Lock Task mode requires that application to be explicitly allowlisted via `setLockTaskPackages()`.

When the user taps an approved app on the Active Session screen:
1. `packageManager.getLaunchIntentForPackage(packageName)` resolves the launcher activity.
2. The intent is launched with `FLAG_ACTIVITY_NEW_TASK`.
3. Because the package is in the active Lock Task allowlist, Android launches it seamlessly within the managed kiosk window without prompting or breaking confinement.
4. When the user backs out of the external application, they return directly to `MainActivity` (the kiosk home).

