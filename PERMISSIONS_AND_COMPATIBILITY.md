# Permissions, Version Compatibility & Known Limitations

## 1. Declared Permissions & Rationale

| Permission | Protection Level | Purpose & Justification |
|---|---|---|
| `BIND_DEVICE_ADMIN` | System Signature | Enforces that only the Android System can bind to `FocusDeviceAdminReceiver` for DPC commands. |
| `RECEIVE_BOOT_COMPLETED` | Normal | Allows `BootCompletedReceiver` to restore active focus sessions or safely finalize expired sessions upon reboot. |
| `POST_NOTIFICATIONS` | Runtime (API 33+) | Permits `FocusLockService` to display the ongoing session countdown notification. |
| `FOREGROUND_SERVICE` | Normal | Required to run `FocusLockService` in the background during active sessions. |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Normal (API 34+) | Specifically typed for continuous countdown timer and session status display. |
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | Normal (API 31+) | Allows `AlarmManager` to fire at the exact millisecond a session ends, waking the phone from deep Doze. |
| `QUERY_ALL_PACKAGES` | Privileged / DPC Exempt | Enables the Application Discovery engine to list installed applications for user selection. (Permitted for Device Owner / DPC apps by Google Play policy). |
| `CALL_PHONE` | Dangerous | Enables direct dialing for emergency calls from the kiosk dashboard. |

---

## 2. Android Version Compatibility Notes

| Android Version | API Level | Behavior & Special Considerations |
|---|---|---|
| **Android 7.0 - 8.1** | API 24 - 27 | Basic Lock Task mode supported (`setLockTaskPackages`). Status bar customization features are not available (defaults to standard Lock Task restrictions). |
| **Android 9.0 (Pie)** | API 28 | Introduces `setLockTaskFeatures()`: permits fine-grained control over `SYSTEM_INFO`, `NOTIFICATIONS`, `HOME`, and `GLOBAL_ACTIONS`. |
| **Android 10 - 11** | API 29 - 30 | Strict background activity launch restrictions. Focus Lock uses foreground services and notification PendingIntents. Package visibility requires `<queries>` declarations in Android 11+. |
| **Android 12 - 13** | API 31 - 33 | Introduces exact alarm permissions (`SCHEDULE_EXACT_ALARM`). Runtime notification permissions (`POST_NOTIFICATIONS`) required on Android 13+. |
| **Android 14 - 15** | API 34 - 35 | Strict foreground service types enforced (`foregroundServiceType="specialUse"` with `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" ... />`). Predictive back gesture support. |

---

## 3. Known Limitations & Platform Constraints

1. **Device Owner Requirement**:
   - Android Enterprise security model dictates that Device Owner status can only be provisioned on a device with zero registered accounts or during the out-of-box initial setup wizard. It cannot be granted dynamically by user consent alone.

2. **OEM Skin Inconsistencies (MIUI / HyperOS / EMUI)**:
   - Aggressive battery managers on certain Chinese OEM skins may attempt to kill background broadcast receivers or restrict exact alarms. Users on these devices should set Focus Lock's battery optimization to "No Restrictions".

3. **External Application Internal Intent Restrictions**:
   - If an allowed external application (e.g., a third-party calculator) attempts to launch an unapproved external activity (e.g., an ad or external web link), Android will block the unapproved activity while in Lock Task mode. This is by design to prevent confinement leakage.

4. **Multi-SIM / Carrier Emergency Behaviors**:
   - Emergency calling (`112`, `911`, `999`) is routed directly through the Android telephony framework and bypasses application restrictions regardless of Lock Task configuration.

