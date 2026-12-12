# SuperShade Fast 1.9.37-fast.1 (experimental)

Modified from the supplied SuperShade 1.9.37 source. No root required beyond the original app's normal permission requirements. Themes and layouts unchanged.

## Changes
- Remove the separate pre-dismiss spring / 180ms animation, use one 120ms slide/fade and a 145ms overlay removal delay.
- Shorten the initial gesture/back suppression window to 120ms; reduce swipe distance and fling thresholds.
- Fade the scrim during closing; preserve Together mode's existing collapse-first behavior and notification scrolling.
- Listen for system Home/Recents close-dialog broadcasts and narrowly scoped Pixel Launcher accessibility events. Do not consume actual Home/Recents key events. Android may not deliver these events on all builds, so navigation behavior is experimental.
- Debug build retains upstream `.debug` application ID, separate from the normal release. App label SuperShade Fast.

## Build on Windows
1. Install Android Studio and Android SDK Platform 36 via SDK Manager. Use JDK 21 (Android Studio's bundled runtime if version 21).
2. Extract this archive. Open the project folder in Android Studio and allow Gradle sync, then run Build-Fast.bat (or use the IDE's Generate APKs option for debug).
3. APK: `app/build/outputs/apk/debug/app-debug.apk`.
4. Disable original SuperShade first (including its accessibility service), install the debug APK, then enable Fast and grant its permissions/Shizuku access as required. Settings will be separate. If an upstream debug build is installed, it may need removal first due to signature mismatch.
5. Test swipe-up from bottom handle, quick upward flick, Home, Recents, Back, notification scrolling, Together mode, and both Fold displays. To revert, disable/uninstall Fast and re-enable original.

## Build status
Source edits only. Gradle download was blocked by DNS/network restrictions in the editing environment and Android SDK is absent. No APK has been built or device-tested. Android 17 beta compatibility, Home/Recents delivery, and actual timing are not verified. The original ZIP refers to Apache 2.0 in README but does not contain its linked LICENSE file; standard Apache license text is included here.
