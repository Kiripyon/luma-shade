# Luma Shade

[![Latest release](https://img.shields.io/github/v/release/Kiripyon/luma-shade?style=flat-square&color=36BCF7&labelColor=1a1b27&label=Stable)](https://github.com/Kiripyon/luma-shade/releases/latest)
[![Pre-release](https://img.shields.io/github/v/release/Kiripyon/luma-shade?include_prereleases&style=flat-square&color=A78BFA&labelColor=1a1b27&label=Beta)](https://github.com/Kiripyon/luma-shade/releases)

A smooth, One UI–style notification shade for Android. No root needed.

<p align="center">
  <img src="docs/screenshots/oneui.png" width="32%" alt="One UI style shade with Quick Settings and a music player" />
  <img src="docs/screenshots/glass.png" width="32%" alt="Glass theme, a Control Center–style layout" />
  <img src="docs/screenshots/tiles.png" width="32%" alt="Editing Quick Settings tiles" />
</p>

## What it does

- **Swipe down from the top** and Luma opens instead of Android's shade, following your finger.
- **Quick Settings, notifications and media** in one panel, with themes: One UI, Glass, Pixel, Material, Nothing and Cyberpunk.
- **Notifications** that group by app, with one-tap replies, pop-ups, snooze and swipe to dismiss. Long-press one to copy its text.
- **Your rules, your shade:**
  - *App rules* per app: no pop-ups, silent, hidden, or a **digest** that holds an app's notifications and shows them together at set times.
  - *Keyword rules* that hide or silence anything containing a word, in every app or just one, with a box to try them out.
  - *Quiet hours* with no pop-ups overnight, and an option to switch Do Not Disturb on for the same hours.
- **Now bar:** a small pill at the top for the most important live item (call, screen recording, timer, navigation).
- **Tiles that work:** Wi-Fi, mobile data, camera and mic access, screen recording with sound, Extra Dim with its own strength slider, and other apps' tiles.
- **Layout presets:** save a look (theme, colours, tiles, density) under a name and switch back to it.
- **Remembers what you dismissed**, if you turn it on: the history list is off by default, kept only on your phone, and never saves one-time codes.
- **Back up and restore** your settings as a readable file.
- **Foldable-friendly:** notifications and Quick Settings side by side on the big screen.

## Install

1. Download the latest `Luma-Shade-<version>.apk` from [Releases](https://github.com/Kiripyon/luma-shade/releases/latest) (*Pre-release* builds are betas).
2. Open Luma Shade and follow the setup guide.

Needs Android 10 or newer. [Shizuku](https://github.com/RikkaApps/Shizuku) is optional but unlocks the most, such as fully replacing Android's own pull-down.

## Credits

Inspired by and originally built from **[SuperShade](https://github.com/thejaustin/SuperShade)** by thejaustin. Thank you! Luma Shade has since been heavily reworked, and the original licence and copyright notices are kept.

**Most of Luma Shade has been written with AI assistance** (Anthropic's Claude), directed and tested on real phones by its maintainer.

Licensed under the [Apache License 2.0](LICENSE). Built with Jetpack Compose, Koin, Shizuku and Coil.
