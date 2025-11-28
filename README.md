# RFID Reader Integration Guide

This project embeds the RF88 SDK inside a React Native app and exposes a set of native modules (`UHFBridge`, `RFIDNavigation`, `RFIDConnection`, `HardwareButton`). Use this guide to provision your environment, build the mobile app, deploy the native artifacts, and verify single vs. continuous scanning.

---

## 1. Prerequisites

- **Hardware**: RF88 handheld reader, USB/charging cable, Android 9+ device (or RF88 with cradle).
- **Host OS**: Windows 10+ (current dev machine is `win32 10.0.26120`).
- **Android Studio**: 2024.1.1 *Koala* or newer (matching `ReferenceDoc/RfidSample/README.md`).
- **JDK**: 17 (ensure Android Studio uses the same JDK when opening the sample or main app).
- **Android SDK**: Platform 34 + latest build-tools.
- **Node.js / Yarn**: currently using npm via `package-lock.json`; ensure Node 18+ for React Native 0.74.
- **USB debugging** enabled on the target Android device; `adb` available on PATH.

---

## 2. Repository Layout

| Path | Purpose |
| ---- | ------- |
| `App.tsx`, `src/` | React Native UI (screen `src/screens/RfidScan.jsx` drives RFID) |
| `android/app/libs/` | Vendor SDK artifacts (`device.sdk.jar`, `device.sdk.rfid.aar`, etc.) |
| `android/app/src/main/java/com/rfidm/` | Custom native modules (bridge logic, hardware trigger handler) |
| `ReferenceDoc/RfidSample/` | Official vendor sample app + SDK JavaDoc (reference for API usage) |
| `ReferenceAPKBuild/app-release.apk` | Latest vendor APK (sanity reference) |

---

## 3. Installing Dependencies

1. **JavaScript packages**
   ```bash
   npm install
   ```

2. **Android native**
   - Open `android/` in Android Studio 2024.1.1+.
   - Let Gradle sync; ensure the IDE uses JDK 17.
   - Confirm `local.properties` points to your Android SDK.

3. **iOS (optional)**: Run `cd ios && pod install` if you intend to build for iOS (RF88 SDK is Android-only today).

---

## 4. Building & Running

### Metro + React Native CLI
```bash
# Terminal 1
npx react-native start

# Terminal 2
npx react-native run-android
```

### Android Studio
1. Select the `android` module.
2. Choose a connected RF88/Android device.
3. Use *Run > Run 'app'* (debug) or *Build* for release bundles/APKs.

---

## 5. Native Module Responsibilities

| Module | Description |
| ------ | ----------- |
| `UHFBridgeModule` | Wraps `device.sdk.rfid.RFIDController`. Handles init, connect/disconnect, power control, inventory, and pushes `uhf_onTag` / `uhf_onState` events. Continuous mode is managed via `setEnableContinuousMode`. |
| `RFIDNavigationModule` | Launches vendor sample activities (Bluetooth pairing UI, configuration, etc.). |
| `RFIDConnectionModule` | Pipes native connection state into JS via `onConnectionStateChanged` DeviceEventEmitter. |
| `HardwareButtonModule` | Captures hardware trigger keys (`hardware_trigger` events). |

### Continuous vs Single Scan
In `UhfBridgeModule`:
- `inventorySingle()` disables continuous mode and starts `inventory()`.
- `startInventoryLoop()` enables continuous mode and starts `inventory()`; `stopInventory()` disables it before issuing `controller.stop()`.
- `RfidScan.jsx` listens for both UI presses and hardware triggers, calling `UHFBridge.startInventoryLoop()` / `stopInventory()` appropriately.

---

## 6. App Workflow

1. **Connect**
   - Tap **Connect** to launch `RFIDNavigation.openBluetoothConnection()` (or `UHFBridge.connect()` if available).
   - Wait for `Connected` status (state propagated from `RFIDConnectionModule`).

2. **Choose Mode**
   - **Single**: Tapping or pressing the trigger performs one inventory cycle (auto-stops after first EPC). UI status updates to "Single scan complete".
   - **Continuous**: Starts hardware looping until the user taps **Stop Continuous Scan** or releases the trigger. Native bridge keeps continuous mode enabled only while scanning.

3. **Power Control**
   - Slider in `RfidScan.jsx` calls `UHFBridge.setPower()` (5–30 dBm). The native module forwards to `RFIDController.setPower`.

4. **Tag Processing**
   - `uhf_onTag` events update a Map to increment counts and show RSSI/frequency if present (SDK can include these when packet options are set).

5. **Disconnect**
   - **Disconnect** button calls `UHFBridge.disconnect()` and `stopInventory()` to free the radio.

---

## 7. Hardware Trigger Notes

- Android `MainActivity` forwards `onKeyDown/onKeyUp` to `HardwareButtonModule`.
- React Native listens to `hardware_trigger` events and mirrors the UI button logic (press = start, release = stop in continuous mode).

---

## 8. Reference Materials

- **Vendor sample**: `ReferenceDoc/RfidSample`  
  Build it in Android Studio to compare behavior with our app.
- **JavaDoc**: `ReferenceDoc/RfidSample/javadoc/device/sdk/rfid/RFIDController.html` for the full SDK API (continuous mode, packet options, mandatory commands).
- **Vendor APK**: `ReferenceAPKBuild/app-release.apk` for on-device validation.

---

## 9. Troubleshooting

| Symptom | Fix |
| ------- | ---- |
| `State: DISCONNECTED` | Ensure reader is powered, paired via Bluetooth, and `RFIDNavigation.openBluetoothConnection()` completes. |
| Continuous scan never stops | Verify trigger release is received (`hardware_trigger` event). If not, make sure `HardwareButton.enable()` ran and the device key codes exist in `SUPPORTED_KEYS`. |
| No tags seen | Ensure antenna power > 10 dBm, tags are in field, and `UHFBridge.init()` succeeded (check logcat for "UHF Bridge initialized"). |
| SDK errors | Reinstall vendor `.aar`/`.jar` files under `android/app/libs/` from the reference package. |

---

## 10. Next Steps

- Document any custom packet-option configuration (`setPacketOption`) once requirements are finalized.
- Add automated instrumentation tests for connection events if CI devices are available.

For additional support, refer to the vendor guidance in `ReferenceDoc/RfidSample/README.md` or contact the RF88 integration representative with device logs and environment details.

