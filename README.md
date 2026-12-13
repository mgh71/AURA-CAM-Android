# AURA CAM

Android starter project for the SFIORD Y335 PTZ bulb camera. It provides a Persian/English, RTL/LTR Jetpack Compose interface and protocol-neutral camera contracts. It is an honest UI/demo build, not a working Y335 client yet.

## Current status

- Kotlin, Jetpack Compose, Material 3, MVVM-style screen state, and a camera adapter boundary are in place.
- The dark blue UI includes a joystick-style PTZ control, demo favorites, Smart Patrol dwell settings, recording/event/tracking status, language switching, and Wi-Fi QR provisioning screens.
- All camera capabilities start as `UNKNOWN`. The included `DemoCameraAdapter` never sends network traffic. Buttons that depend on the camera explain that they are demo-only.
- Continuous recording and event markers are modeled as separate adapter operations. Intended tracking targets are general motion, people, vehicles, and animals; after tracking, Patrol should resume.
- No Y335/CareCam Pro QR payload, cloud API, credentials, ONVIF endpoint, RTSP URL, or camera command is embedded or fabricated. The pairing screen deliberately does not render a scannable code.
- The form does not transmit or persist Wi-Fi credentials. Avoid entering sensitive credentials in demo builds.

## Requirements

- Android Studio with Android SDK Platform 35 installed.
- JDK 17.
- Gradle 8.9 (Android Gradle Plugin 8.7.3).

Open this directory in Android Studio, allow Gradle sync, then choose **Build > Build App Bundle(s) / APK(s) > Build APK(s)**. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

From a terminal with Gradle 8.9 and Android SDK configured:

```shell
gradle --no-daemon assembleDebug
```

The GitHub Actions workflow builds the same debug APK on pushes to `main`/`master`, pull requests, or manual dispatch. Download it from the `aura-cam-debug-apk` workflow artifact.

## Project layout

```text
app/src/main/java/com/auracam/MainActivity.kt       Compose UI and demo MVVM state
app/src/main/java/com/auracam/domain/camera/CameraContracts.kt  Protocol boundary
app/src/main/java/com/auracam/data/demo/DemoCameraAdapter.kt    Non-network demo adapter
app/src/main/AndroidManifest.xml
.github/workflows/android.yml
```

## Verified integration work still required

The supplied device ID, firmware string, and SDK version help identify the installed camera but do not define its wire protocol. Before implementing a real adapter, obtain an official SDK/API and license terms, or test a documented standard against this exact camera and firmware:

1. Establish authenticated ONVIF discovery and verify PTZ movement, stop, preset save/recall, and any patrol support on the Y335.
2. Verify RTSP stream URL/authentication and supported codecs on the device; do not assume advertised support works in this firmware.
3. Obtain the official QR provisioning format and account/cloud pairing flow from the vendor. Until then, QR setup stays a nonfunctional UI.
4. Confirm whether recording, motion events, and tracking are camera-side capabilities. The app cannot promise unattended scheduling while the phone is off unless a camera-side scheduler or always-on local controller is verified.
5. Implement LAN and remote transports with authenticated TLS where supported, secure credential storage, timeouts, and explicit capability discovery. Avoid exposing camera ports directly to the internet.

Keep each integration behind `CameraAdapter`. Report unsupported functions as `NO`, untested functions as `UNKNOWN`, and only promote a capability to `YES` after device-level verification.

## Architecture notes

The UI currently uses a small `ViewModel` as demo state and depends on `CameraAdapter`, which keeps protocol choices replaceable. A production iteration should split domain use cases, repositories, persistence, background scheduling, secure settings, and protocol implementations into modules/packages. It should also move visible text to Android string resources for translator workflows. No background worker is enabled because a worker cannot keep a camera patrol running without a verified reachable control endpoint and scheduling strategy.

## License

No license has been selected. Add one before publishing or accepting external contributions.
