# Device Provisioning Guide - Android Focus Lock

Android Focus Lock requires **Device Owner** status to invoke `setLockTaskPackages()` and `setLockTaskFeatures()`. This document covers both the **Development (ADB)** and **Production (Android Enterprise QR Code)** provisioning methods.

---

## 1. Development Provisioning (ADB)

This method is recommended for physical development devices and emulators.

### 1.1 Prerequisites
1. Enable **Developer Options** on your test device:
   - Go to `Settings` -> `About Phone`.
   - Tap `Build Number` 7 times.
2. Enable **USB Debugging** in `Settings` -> `System` -> `Developer Options`.
3. **CRITICAL REQUIREMENT - Remove all user accounts**:
   - Device Owner can only be granted to an app if **zero user accounts** exist on the device.
   - Go to `Settings` -> `Accounts` (or `Passwords & Accounts`).
   - Remove all Google accounts, Samsung accounts, WhatsApp, email accounts, etc.
   - If a work profile exists, remove it.
   - If an account cannot be removed, a factory reset of the test device is required.

### 1.2 Installing the Application
Connect the device to your computer via USB and install the debug build:
```bash
./gradlew installDebug
```
Or via ADB:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 1.3 Setting Device Owner
Run the following command via ADB:
```bash
adb shell dpm set-device-owner tech.sociallink.myphonelock/.dpc.FocusDeviceAdminReceiver
```

#### Expected Output:
```
Success: Device owner set to package ComponentInfo{tech.sociallink.myphonelock/tech.sociallink.myphonelock.dpc.FocusDeviceAdminReceiver}
Active admin set to component {tech.sociallink.myphonelock/tech.sociallink.myphonelock.dpc.FocusDeviceAdminReceiver}
```

### 1.4 Verifying Device Owner Status
Open Android Focus Lock and navigate to the **Device Provisioning** screen. The status badge will display:
> **Device Owner: Active (Hardware kiosk restriction privileges are fully granted)**

You can also verify from the terminal:
```bash
adb shell dumpsys device_policy
```
Look for `Device Owner:` containing `tech.sociallink.myphonelock`.

### 1.5 Troubleshooting ADB Errors

| Error Message | Cause | Resolution |
|---|---|---|
| `java.lang.IllegalStateException: Not allowed to set the device owner because there are already some accounts on the device` | An account is signed in on the phone | Open `Settings` -> `Accounts` and remove every single account. Then re-run the command. |
| `java.lang.IllegalStateException: Not allowed to set the device owner because there are already some users on the device` | Multiple users or work profiles exist | Remove guest or secondary users in `Settings` -> `Multiple Users`. |
| `Unknown component ComponentInfo{...}` | App is not installed | Run `./gradlew installDebug` or `adb install` first. |

---

## 2. Unprovisioning / Removing Device Owner

To remove Device Owner status from your test device during development:

### Option A: Via ADB (Without Factory Reset)
```bash
adb shell dpm remove-active-admin tech.sociallink.myphonelock/.dpc.FocusDeviceAdminReceiver
```
Then uninstall the application:
```bash
adb uninstall tech.sociallink.myphonelock
```

### Option B: Factory Reset
Settings -> System -> Reset options -> Erase all data (factory reset).

---

## 3. Production Provisioning (Android Enterprise QR Code)

For production deployment on dedicated devices (or personal dedicated focus phones), provisioning must be performed during the initial device setup wizard.

### 3.1 QR Code Provisioning Steps
1. Perform a **factory reset** on the device (or start from a new, out-of-the-box phone).
2. On the first setup screen ("Welcome" / "Hi there"), **tap anywhere in empty space 6 times**.
3. The device will open the built-in QR code camera scanner.
4. Scan the provisioning QR code containing the JSON configuration below.
5. The device connects to Wi-Fi, automatically downloads the Focus Lock APK, sets it as Device Owner, and opens the initial setup screen.

### 3.2 Production Enrollment JSON Schema
Encode the following JSON into a standard QR code:

```json
{
  "android.app.extra.PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME": "tech.sociallink.myphonelock/.dpc.FocusDeviceAdminReceiver",
  "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_DOWNLOAD_LOCATION": "https://example.com/downloads/focuslock-release.apk",
  "android.app.extra.PROVISIONING_DEVICE_ADMIN_PACKAGE_CHECKSUM": "YOUR_APK_SHA256_CHECKSUM_IN_HEX_OR_BASE64",
  "android.app.extra.PROVISIONING_LEAVE_ALL_SYSTEM_APPS_ENABLED": true,
  "android.app.extra.PROVISIONING_SKIP_ENCRYPTION": false,
  "android.app.extra.PROVISIONING_WIFI_SSID": "YourWiFiSSID",
  "android.app.extra.PROVISIONING_WIFI_PASSWORD": "YourWiFiPassword",
  "android.app.extra.PROVISIONING_WIFI_SECURITY_TYPE": "WPA"
}
```

### 3.3 Zero-Touch Enrollment
For enterprise-purchased devices, Focus Lock can be mapped directly in the Google Zero-Touch portal or Samsung Knox Mobile Enrollment (KME) by specifying `tech.sociallink.myphonelock` as the DPC.

