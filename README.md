# Luma Shade

[![Latest release](https://img.shields.io/github/v/release/Kiripyon/luma-shade?style=flat-square&color=36BCF7&labelColor=1a1b27&label=Stable)](https://github.com/Kiripyon/luma-shade/releases/latest)
[![Pre-release](https://img.shields.io/github/v/release/Kiripyon/luma-shade?include_prereleases&style=flat-square&color=A78BFA&labelColor=1a1b27&label=Beta)](https://github.com/Kiripyon/luma-shade/releases)

A fast, fluid, Samsung One UI–style notification shade for Android, with no root required.

Luma Shade replaces the stock notification shade with its own overlay: Quick Settings, notifications, media controls, and brightness and volume sliders, all in one swipe. It is tuned to feel like part of the system: the panel follows your finger, closes on Home, Back or Recents, and stays ready in the background without using battery while hidden.

---

## ✨ Features

- **One UI–inspired design.** One UI, Pixel and Pure Material layouts. System, Dark, Light and AMOLED themes, plus accent colours.
- **Native-feeling motion.** The panel follows your finger 1:1, finishes with velocity-aware springs, and can be interrupted at any point. Home, Recents, Back, locking and opening a notification all close it through one coordinated path.
- **Quick Settings.** An expandable tile grid with live subtitles, Wi-Fi and Bluetooth cards, and a paired-devices sheet.
- **Brightness and volume.** Pill sliders with subtle system haptics.
- **Notifications.** Categories, swipe to dismiss, groups, pins, snooze and undo, plus inline reply.
- **Media controls.** An album-art backdrop and transport controls.
- **Performance & Motion settings.** Quality, Balanced and Performance presets, with controls for blur, animation duration, preloading, high refresh rate and reduced motion.
- **Developer diagnostics.** Record a session and export a privacy-safe performance report.
- **Foldable support.** Works on inner and outer displays and adapts when you fold or rotate.

## 📋 Requirements

- Android 10+ (Android 12+ recommended)
- Notification Access and Display over other apps permissions
- [Shizuku](https://github.com/RikkaApps/Shizuku), optional but recommended. Without it, the system shade can't be fully suppressed. No root is needed.

## 📦 Install

Open the [Releases](https://github.com/Kiripyon/luma-shade/releases) page on your phone:

- **Stable:** the release marked *Latest*. Download `Luma-Shade-<version>.apk`.
- **Beta:** releases marked *Pre-release*. These are for testing and never replace stable.

Every build installs as an update over the previous one. You can roll back to an older version by building it again with the *Versioned release* workflow. That gives it a newer version code, so it installs over the newer one and keeps your settings.

After installing, open Luma Shade, grant the permissions shown in the setup hub, and swipe down from just below the status bar.

<details>
<summary>🛠️ Building from source</summary>

GitHub Actions builds every push:

- `build.yml` builds the optimised release APK and a debug APK. Pushes to `main` publish the `latest-build` download.
- `release.yml` creates versioned stable or beta releases.
- `macrobenchmark.yml` runs the emulator regression tests, frame benchmarks and baseline-profile generation.

Locally you need the Android SDK (API 36) and JDK 21:

```bash
git clone https://github.com/Kiripyon/luma-shade.git
cd luma-shade
./gradlew :app:assembleRelease
```

See `docs/` for the performance audits and architecture notes.

</details>

## 📃 Licence and credits

Licensed under the [Apache License 2.0](LICENSE).

Luma Shade is an independent project. It began from the open-source SuperShade project (Apache 2.0); the licence and original copyright notices are kept as that licence requires. It has since been substantially modified, and the shade engine, motion system, performance work and release tooling are Luma Shade's own.

Built with Jetpack Compose, Koin, Shizuku and Coil.
