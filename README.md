# AURA CAM

Android app for local SFIORD Y335 camera control. The app now uses ONVIF for local discovery, PTZ, profile/stream URI retrieval, and generic motion events; AndroidX Media3 plays the RTSP stream. These standard-protocol features are implemented, but exact compatibility with the user's Y335 firmware has not yet been device-tested.

## Features that can work over local ONVIF/RTSP

- Discover ONVIF cameras on the same Wi-Fi/LAN.
- Enter the camera's ONVIF username and password in the app, connect, and retrieve a video profile and RTSP URI.
- View RTSP live video with Media3.
- Use the joystick for directional PTZ commands; release to send stop.
- Save the current ONVIF absolute PTZ position as an app favorite and recall it. Favorites are in memory for the current connection and are cleared on reconnect/app restart.
- Run a dwell-time patrol between saved positions while the app process remains alive.
- Subscribe to the generic ONVIF `VideoSource/MotionAlarm` event and show time markers if the camera exposes that event.
- Switch Persian/English and RTL/LTR; dark blue Compose UI.

## Required first run

1. Keep the phone on the same local network as the camera. Enable ONVIF in the camera/vendor settings if that option exists.
2. Find the camera with **Setup > Discover cameras on LAN**.
3. Enter the ONVIF account credentials that are configured on the camera. The app does not set or guess a password. Credentials stay in process memory and are not saved to disk.
4. Connect, then verify live video, each PTZ direction, stop-on-release, saving/recalling a position, and motion-event subscription on this exact Y335.

If discovery returns nothing, ONVIF may be disabled, blocked by the access point, unavailable on that firmware, or exposed on an address not advertised through WS-Discovery. Use Onvier or another ONVIF scanner on the same LAN to verify the service URL, then enter that full URL in AURA CAM. Do not enter an RTSP URL in the ONVIF service field.

## Features still requiring vendor support or device verification

- **Continuous recording:** this app does not write or control video recordings. Keep the camera's continuous SD-card recording enabled in CareCam Pro until a Y335-supported ONVIF recording service or official SDK is confirmed. Recording and event markers are separate behaviors.
- **Event markers:** generic ONVIF motion markers work only if this firmware returns the event. The marker is in the app; it does not prove that video was recorded.
- **Person/vehicle/animal recognition and auto tracking:** generic ONVIF motion events do not identify those object classes or steer the camera. This requires a verified camera-side feature/API or a separately selected and tested vision model. The intended behavior is to resume Patrol after tracking ends.
- **Patrol without the app/phone:** current patrol is controlled by an app coroutine. It stops if Android kills the process or the phone powers down. Unattended operation requires verified camera-side preset-tour support or a separate always-on controller. A screen-off phone may still work while the process remains alive, but Android does not guarantee that here.
- **QR Wi-Fi pairing and CareCam cloud remote access:** the screen remains a placeholder. No official QR payload or cloud API is available in this repository. Provision the camera through CareCam Pro for now.
- **Remote control:** there is no built-in vendor cloud transport. For remote access, use a VPN such as WireGuard/Tailscale to reach the camera's LAN address; do not expose its ONVIF/RTSP ports directly to the public internet. ONVIF/RTSP on a local camera commonly uses cleartext transport, so use it only on a trusted LAN or inside a VPN tunnel.

Reports of other CareCam devices supporting ONVIF/RTSP do not verify this particular Y335. ONVIF conformance is tied to exact product and firmware; the authoritative ONVIF database explains this version-specific scope: https://www.onvif.org/conformant-products/. The Android Media3 RTSP implementation supports H.264 (with SDP SPS/PPS) and a limited set of audio formats: https://developer.android.com/media/media3/exoplayer/rtsp. The ONVIF Java client used here documents WS-Security digest, discovery, media URI, PTZ, and PullPoint events; its own listed test device is a different camera: https://github.com/Hyeon-moGu/onvif-java.

## Build

- Android Studio with Android SDK Platform 35.
- JDK 17.
- Gradle 8.9 / Android Gradle Plugin 8.7.3.

Open the repository in Android Studio and run **Build > Build APK(s)**, or run:

```shell
gradle --no-daemon assembleDebug
```

GitHub Actions builds only the ARM 64-bit (`arm64-v8a`) debug APK and uploads `app-arm64-v8a-debug.apk` as the `aura-cam-arm64-v8a-debug-apk` artifact on push, pull request, or manual dispatch. This APK is for 64-bit ARM Android devices; it is not intended for 32-bit ARM or x86 devices.

## Source layout

```text
app/src/main/java/com/auracam/MainActivity.kt
app/src/main/java/com/auracam/domain/camera/CameraContracts.kt
app/src/main/java/com/auracam/data/onvif/OnvifCameraAdapter.kt
app/src/main/AndroidManifest.xml
.github/workflows/android.yml
```

The ONVIF Java dependency is Apache-2.0 licensed. Keep protocol operations behind `CameraAdapter`; do not advertise a feature as supported until it passes against this exact camera and firmware.
