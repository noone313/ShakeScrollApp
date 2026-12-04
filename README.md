<div align="center">

# 🌊 Velo

### Shake to scroll — hands-free Reels, Shorts, and TikTok

Velo turns a natural phone shake into a swipe. It runs quietly in the background, listens to the accelerometer, and scrolls the short-video app in front of you — with no screen reading, no accounts, and no network access.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.20-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-2024.02-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![No Internet](https://img.shields.io/badge/Permissions-No%20Internet-e11d48)](app/src/main/AndroidManifest.xml)
[![No Play Services](https://img.shields.io/badge/Dependencies-No%20Play%20Services-5f6b7a)](app/build.gradle.kts)

**Created by Baqer Ali**

[Download](https://github.com/noone313/ShakeScrollApp/releases) · [Report a bug](https://github.com/noone313/ShakeScrollApp/issues/new) · [Source code](https://github.com/noone313/ShakeScrollApp)

**English** · [العربية](README.ar.md)

</div>

---

## ✨ What it does

Velo is a native Android app built with Kotlin and Jetpack Compose. An accessibility service dispatches a vertical swipe gesture when the motion detector accepts a shake, so you can move between videos while walking, cooking, or holding the phone with one hand. A small floating capsule with previous/next buttons is available when shaking is not convenient.

The app never reads screen content. It only sends gesture descriptions to the system.

## 🚀 Features

- 📳 **Shake detection** — threshold-based peak detection on the linear accelerometer with cooldown and hysteresis, so one shake is counted once.
- 🎚️ **Sensitivity profiles** — Stationary, Walking, Transit, and Lying presets that adjust sensitivity, cooldown, and the optional jerk threshold.
- 🧑‍🏫 **“Teach me” calibration** — shake naturally five times and Velo suggests a sensitivity value for your grip and motion.
- 🧭 **Optional direction detection** — up = next, down = previous. Off by default, so any shake simply advances. Includes an invert switch.
- ⏱️ **Optional smooth-motion filter** — rejects walking-like motion at the cost of requiring faster shakes. Off by default.
- ✌️ **Double shake** — two shakes trigger “previous”; the single shake is delayed until the window closes.
- 📱 **Tilt actions** — tilt left or right to mute audio or pause detection (needs a gravity sensor; disabled automatically if missing).
- 👜 **Pocket mode** — pauses detection while the proximity sensor is covered.
- 🫧 **Floating capsule** — draggable previous/next capsule with size, opacity, theme, and custom-color options; optional auto-hide to a thin edge strip.
- 🔊 **Feedback** — light or medium haptics and an optional short sound that respects silent mode and Do Not Disturb.
- 🔉 **Volume-key control** — up = previous, down = next, with an activation scope; ignored during calls.
- ⚡ **Quick Settings tile** — start or stop Velo and see its state from the notification shade.
- 🔋 **Battery-aware service** — a single foreground service keeps the sensor alive; detection stops when the service stops.
- ⏹️ **Stop completely** — a confirmed “Stop Velo completely” button in Settings stops detection, the capsule, and the service.
- ℹ️ **About** — shows the app version and “Developed by baqer ali”.
- 🌍 **Arabic and English UI** — every setting is persisted in DataStore and restored on launch.

## 🔒 Privacy

- **No internet permission.** The app cannot upload or download anything.
- **No accounts, ads, or telemetry.**
- **No screen reading.** The accessibility service is configured for gestures only and ignores window content and events.
- **No Play Services.** Everything runs on the Android platform APIs.

## 📥 Install

1. Open [GitHub Releases](https://github.com/noone313/ShakeScrollApp/releases).
2. Download the latest `Velo-<version>.apk` (signed release build) together with its `Velo-<version>.apk.sha256` checksum. Verify the checksum before installing.
3. Allow your browser or file manager to install unknown apps, then open the APK.
4. Launch Velo and grant:
   - **Display over other apps** — for the floating capsule.
   - **Accessibility service** — to perform swipes. Velo does not read your screen.
   - **Notifications** (optional) — to keep the service running in the background.
5. Tap **Start**, then shake the phone in a short-video app.

> If the accessibility status shows **Not connected**, turn the service off and on once in system settings. Android sometimes keeps a stale listing after an app update.

## 📱 Quick usage

- **Shake normally** — any accepted shake sends “next” by default.
- **Turn on direction detection** — up = next, down = previous; use invert if the phone is held the other way.
- **Open the floating capsule** — tap its buttons for previous/next without shaking, or drag it where it fits.
- **Fine-tune sensitivity** — lower numbers mean higher sensitivity. Use **Teach me** in the Sandbox screen for a suggested value.
- **Walking false positives** — enable the smooth-motion filter or pick the Walking profile.

## 🎛️ Settings at a glance

| Setting | Default | Notes |
| --- | --- | --- |
| Sensitivity | 1.5 g | Peak acceleration needed to accept a shake |
| Cooldown | 800 ms | Minimum time between swipes (500 ms floor) |
| Swipe distance | 55% | Share of screen height per gesture |
| Swipe duration | 250 ms | Shorter is faster, longer is smoother |
| Direction detection | Off | Any shake = next until enabled |
| Smooth-motion filter | Off | Enable to reject walking-like motion |
| Double shake | Off | Two shakes = previous |
| Pocket mode / Tilt | Off | Use proximity / gravity sensors |
| Haptics / Sound | Haptics on, sound off | Sound respects silent mode |
| Volume keys | Off | Ignored during calls |
| Capsule theme | Default | Default, dark, light, or custom color |

## 🛠️ Build from source

### Requirements

- Android Studio (or command-line Android SDK) with **JDK 17**.
- Android SDK Platform **34** and matching build tools.
- The Gradle wrapper is included; no separate Gradle install is needed.

From the project root:

```bash
./gradlew assembleDebug
```

Signed release builds and automatic publishing are documented in [RELEASING.md](RELEASING.md).

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Run the JVM unit tests for the pure detection and calibration logic:

```bash
./gradlew test
```

## 🏗️ Project structure

| Path | Purpose |
| --- | --- |
| `app/src/main/java/com/velo/data/` | Settings model, DataStore repository and migrations, enums |
| `app/src/main/java/com/velo/engine/` | Sensor pipeline, foreground service, accessibility service, feedback, volume keys |
| `app/src/main/java/com/velo/engine/detection/` | Pure `ShakeProcessor` state machine, profiles, calibration calculator |
| `app/src/main/java/com/velo/overlay/` | Floating capsule service, Compose capsule UI, styling |
| `app/src/main/java/com/velo/tile/` | Quick Settings tile |
| `app/src/main/java/com/velo/ui/` | Compose screens: home, settings, sandbox, permissions, theme |
| `app/src/main/res/values*/` | Arabic and English strings, accessibility config, icons |
| `app/src/test/java/com/velo/` | JVM unit tests for detection, calibration, profiles, and defaults |

## 🔑 Permissions

| Permission | Why |
| --- | --- |
| `BIND_ACCESSIBILITY_SERVICE` | Dispatch swipe gestures for you. Screen content is never read. |
| `SYSTEM_ALERT_WINDOW` | Show the floating capsule above other apps. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the motion sensor alive while you use other apps. |
| `POST_NOTIFICATIONS` | Show the ongoing service notification (Android 13+). |
| `VIBRATE` | Haptic confirmation for accepted gestures. |
| `MODIFY_AUDIO_SETTINGS` | Tilt-to-mute action. |

No `INTERNET` permission is declared.

## 🧰 Troubleshooting

| Issue | What to check |
| --- | --- |
| Shakes do not scroll | Home screen access card must show **Enabled** (connected). If it shows **Not connected**, toggle the service off/on in accessibility settings. |
| Gesture is cancelled | The system cancels injected swipes if you touch the screen while shaking. Shake without touching it. |
| Too many false shakes | Enable the smooth-motion filter, use the Walking profile, or increase the sensitivity value. |
| Gentle shakes are missed | Lower the sensitivity value or run **Teach me** in the Sandbox. |
| Capsule does not appear | Grant “Display over other apps” and enable the capsule switch. |
| Volume keys change volume | Enable volume-key control and choose a scope; keys are ignored during calls. |
| Detection stops in the background | Keep Velo's battery usage unrestricted in system settings; the service notification should stay visible. |
| Tilt does nothing | The device may lack a gravity sensor; Velo disables the option automatically. |

## 🤝 Contributing

Bug reports and focused improvements are welcome. Please include your device model, Android version, reproduction steps, and what you expected to happen. Do not attach logs or screenshots containing personal information.

## 📄 License

This project is licensed under the [MIT License](LICENSE) — Copyright © 2026 Baqer Ali.

---

<div align="center">
Made with care by <strong>Baqer Ali</strong> 💙
</div>
