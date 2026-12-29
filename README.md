# NERO BLE

Android BLE test utility with a dark NERO interface.

## Current scope
- Generic, non-connectable BLE service advertisement for testing.
- User-selectable test session duration (5–30 seconds).
- Low-power advertising mode and low transmit power.
- Start/stop control and session status.
- No device-brand impersonation or disruptive flooding.

Android controls advertisement cadence internally. The standard Android BLE advertiser API does not expose a reliable transmitted-packet counter.

## Build
Push to `main` or run the **Android APK** workflow manually. Download the debug APK from the workflow artifact.

Minimum Android version: 6.0 (API 23). Bluetooth LE advertising hardware support is required.
