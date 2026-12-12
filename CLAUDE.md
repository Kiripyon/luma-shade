# Luma Shade — Claude Code Guidelines

Custom notification shade replacement for Android. Kotlin + Jetpack Compose + Koin + Shizuku.
Repo: `Kiripyon/luma-shade` (Kotlin package `com.supershade` kept internally; app ID `com.lumashade.personal`)

## Build commands

Local Android SDK is set up (`local.properties` → `sdk.dir`). Builds run on-device.

| Task | Command |
|------|---------|
| Compile check (fast) | `bash scripts/dev/check-build.sh` |
| Build + install debug APK | `bash scripts/dev/build-install-debug.sh` |
| Full debug build only | `./gradlew :app:assembleDebug` |
| CI status | `gh run list --limit 5` |

CI (GitHub Actions) runs on push to `main`/`develop` and on `v*` tags.
- `build.yml` — R8-optimised release APK + debug fallback (same signing key)
- `benchmark.yml` — manual: emulator smoke test + motion benchmark (`ref`, `variant` inputs)
- `release.yml` — signed release APK + GitHub Release on `v*` tag

## Architecture

| Layer | Key classes |
|-------|------------|
| Entry | `MainActivity.kt`, `SuperShadeApplication.kt` (Koin init) |
| Overlay | `ShadeService` (foreground service), `ShadeWindowManager`, `ShadeMotionController` (gesture/animation/dismiss state machine), `ShadeDragTracker` (capture strips) |
| State | `ShadeViewModel` — Koin `single {}` (shared between Service and overlay) |
| Notifications | `NotificationCollector` (NLS) → `NotificationRepository` |
| Shizuku | `StatusBarGovernor` wraps `Shizuku.newProcess()` for `cmd statusbar` commands |
| Settings | `ui/settings/` — DataStore-backed settings |
| Updates | `domain/update/UpdateChecker` — GitHub Releases API, once/24h |

## Critical architecture rules

| Rule | Why |
|------|-----|
| `ShadeViewModel` is `single {}` not `viewModel {}` | Shared between `ShadeService` and overlay — using `viewModel {}` would create a separate instance for each. Never change this. |
| `ShadeWindowManager` keeps one window + `ShadeLifecycleOwner` alive; hidden = view INVISIBLE + lifecycle CREATED, visible = RESUMED | Lifecycle can't re-RESUME after DESTROY, so never DESTROY except when tearing the window down (`destroy()` / preloading off). CREATED stops collection and recomposition while hidden. |
| All open/close motion goes through `ShadeMotionController` | It owns progress and the only animations. Dismiss via `motion.dismiss(reason)`; never add timers or `delay()` before/after animations. |
| Shizuku binder required at runtime | `StatusBarGovernor` needs `Shizuku.newProcess()`. Always guard with `Shizuku.pingBinder()` before any Shizuku call. |

## On-device testing

ADB loopback works without Wi-Fi: `adb connect 127.0.0.1:5555`

Fastest path: `bash scripts/dev/build-install-debug.sh`
This builds a debug APK and installs it directly over ADB. The app requires Shizuku running on the test device for overlay + status bar control.

After install, verify with: `adb -s 127.0.0.1:5555 shell dumpsys activity services | grep ShadeService`

## Git / commits

- Stage files by name, never `git add -A`
- Push `v*` tags to trigger release CI: `git tag v1.9.3 && git push origin v1.9.3`

## Sentry / crash reporting
Check `app/src/main/java/com/supershade/` for any Sentry integration before adding crash logging.
