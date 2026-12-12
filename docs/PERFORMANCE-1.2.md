# Luma Shade 1.2 — Native Feel: audit, changes, measurement plan

Baseline: 1.1.0, published as a stable tagged release (`v1.1.0`). All 1.2 work lives on
`exp/1.2` and ships only as beta pre-releases until it has been tested on the phone.

Status key:
- ✅ changed in 1.2
- 🔍 measured or instrumented; any further change depends on on-device data
- ⏸ deliberately not changed, with the reason given

## 1. Gesture input latency

Touch to first panel movement, stage by stage:

| Stage | Finding | Status |
|---|---|---|
| Capture strip | Touches are delivered straight to our window's `OnTouchListener`, with no accessibility event in the path. (The accessibility strip is a window too, not an event listener.) | ✓ already direct |
| Touch slop | Platform `scaledTouchSlop` (~8 dp). Lowering it would let taps and jitter in the strip area open the shade, steal focus and close the keyboard. On recognition the panel catches up to the finger (no accumulated lag). The catch-up happens while the panel is under 1% visible, inside the 8% fade-in, so it is not seen as a jump. | ⏸ kept; ✓ catch-up |
| Composition backlog | 1.1 resumed the hidden composition only when the window became visible, so the first visible frame also ran any pending recomposition. | ✅ **prewarm on touch-down**: the UI resumes (still invisible) while the finger is inside the slop. If the touch isn't a drag, it suspends again. |
| Window visibility change | One `relayout` when the window turns visible. Unavoidable without keeping a visible full-screen window, which would block touches and break the "hidden = invisible" guarantee. | ⏸ |
| Snapshot propagation | Touch handlers write Compose state outside composition. Propagation relied on the global snapshot manager's next dispatch. | ✅ `Snapshot.sendApplyNotifications()` after each drag write, so the same frame's draw sees it |
| Coroutine hops | The services' `isOpen` observers ran on `Dispatchers.Main`, one message-loop hop per open/close. | ✅ `Main.immediate` |
| Lag accumulation | Drag deltas are applied 1:1. Release starts the spring from the exact last position. | ✓ / ✅ release velocity preserved |
| Refresh rate at gesture start | The shade requests the panel's maximum rate only while visible. During a drag, Android's touch boost already raises the rate before our window appears. Only programmatic opens (keys, broadcasts) can start at 60 Hz. | 🔍 diagnostics log `requested` vs `actual_at_show` for every open |

## 2. Rendering pipeline

| Item | Finding | Status |
|---|---|---|
| Per-frame work | Panel movement is a `graphicsLayer` transform; progress is read only in layer and draw lambdas. No recomposition, measure or layout per frame. | ✓ (1.1) |
| Offscreen layer | With `alpha < 1`, the default compositing strategy rendered the whole panel into an offscreen buffer during the fade-in. | ✅ `CompositingStrategy.ModulateAlpha` |
| WindowManager updates | Blur radius changes only at 0, 3 or 6 coarse steps per gesture. No other per-frame window updates. | ✓ |
| Per-frame allocations | None in the motion path (primitive snapshot state, value-class `TransformOrigin`, no lambdas created per event). The diagnostics recorder allocates one small callback per frame only while recording. | ✓ |
| Overdraw | Full-screen scrim, then the translucent panel, then the cards: two to three layers where the panel is translucent. That is inherent to the frosted look. | ⏸ design |
| Blur cost | Separated in benchmarks (off / 0.75 / 1.0). Window blur is often unavailable on emulators, so the phone report is authoritative. | 🔍 |
| QS expand/collapse | Uses `animateContentSize` (layout animation, a relayout per frame). | ✅ bounce removed; ⏸ conversion to a layer-only animation waits for on-device evidence |

## 3. Animation physics

| Item | Status |
|---|---|
| Separate springs per transition | ✅ Open uses the profile spring. Close is critically damped and ×1.35 stiffer. System dismissals (Home, Recents, app launch, focus loss) are critically damped and ×2. Expand/collapse have no bounce. (`ShadePhysics`, unit-tested) |
| Release velocity | ✅ Passed to the spring as its initial velocity |
| Resistance past the boundary | ✅ Rubber band on the unresisted finger position (no compounding), up to a 3% top-anchored stretch |
| Interruption continuity | ✅ Retargeting keeps the running velocity. Grabbing mid-animation continues from the current position. |
| Overshoot | ✅ Only Quality's open spring is slightly under-damped (ζ 0.86, ~0.5% overshoot). Everything else is ζ = 1. |

## 4. Navigation and system integration

| Item | Finding / change |
|---|---|
| Native Pixel shade flashing | With Shizuku blocking expansion, the system shade can't open. Without Shizuku, a swipe that starts *on* the status bar opens the system shade, and the accessibility fallback then collapses it, so a brief flash is unavoidable without root/Shizuku. The capture strip sits below the status bar to avoid this for normal swipes. ⏸ |
| Duplicate status / nav bars | The system status bar draws above the overlay. Luma's large clock row below it is the One UI design, not a duplicate. The panel draws behind the navigation bar with insets. ✓ |
| Touches after dismissal | Hidden = root view `INVISIBLE`: no surface, no input, no focus. The blocker and strips are toggled the same way. ✅ Regression tests now assert this through `dumpsys window`. |
| Focus retention | Released when hidden (✓). Asserted by tests (✅). |
| Duplicated Home/Recents | One coordinator. Repeats while closing are ignored and logged as `dismiss_ignored` in diagnostics. ✓/🔍 |
| Keyboard | ✅ `SOFT_INPUT_ADJUST_RESIZE` so inline replies aren't covered. Needs device check. |
| Landscape / fold | Configuration changes resize in place (1.1). Diagnostics record display changes. 🔍 |
| Lock screen | ✅ The shade **never opens while the keyguard is showing**. 1.1 could open *under* the keyguard (invisible), then appear on unlock. The lock screen keeps its own private shade. Test added. |
| Secure apps | Hidden overlays are invisible windows, so they don't count as obscuring for touch filtering. The always-present capture strip covers only the top edge. ✓ |
| Overlay permission revoked | ✅ If the system removes the window, the motion state resets and the next open rebuilds it. Test added. |
| Accessibility permission revoked | The service's `onDestroy` removes its strip; the shade keeps working through the foreground service. ✓ |
| Service killed | `START_STICKY` plus preload on restart (1.1). ✓ |

## 5. Haptics

Finding: **haptics never worked**. `SuperHaptics` called `Vibrator.vibrate()`, but the app doesn't declare `VIBRATE`, so every call threw and was swallowed. The one View-based path also passed `FLAG_IGNORE_GLOBAL_SETTING`.

✅ Rebuilt on `View.performHapticFeedback` with system constants: `TOGGLE_ON/OFF`, `SEGMENT_FREQUENT_TICK`, `GESTURE_THRESHOLD_ACTIVATE`, `LONG_PRESS`, `CONFIRM/REJECT`, with fallbacks below API 34.
- No permission is needed.
- The system touch-feedback setting is honoured, plus an app switch (on by default).
- Effects are rate-limited.
- The duplicate long-press haptic on tiles was removed (Compose already provides it).

## 6. On-device diagnostics

✅ Settings → **Developer diagnostics** (off by default). Turn it on, start a recording, use the shade, stop, then save to `Download/LumaShade` or share. The report labels every number as one of:
- **MEASURED (app)**: UI-thread vsync timestamp to frame-submit timestamp (`registerFrameCommitCallback`) per frame. Also touch-down to drag recognised, drag input event to first frame submitted, overlay visible to first frame, dismiss to hidden, memory, refresh rates and lifecycle/dismissal events.
- **MEASURED (system)**: `dumpsys gfxinfo` aggregates (FrameTimeline deadline misses, percentiles), only when Shizuku is connected.
- **ESTIMATE**: missed deadlines and skipped vsyncs derived from the app timestamps.

It doesn't measure touch-sensor or display scan-out latency, and the report says so. No notification content, other apps' package names, account data or tokens are recorded.

Overhead:
- Off: one boolean check per hook.
- On: per-frame callbacks only while the shade is visible, ring buffers, and no disk I/O until export.

JankStats and FrameMetrics need a `Window` object. The shade is a WindowManager view, not an Activity window, so those APIs can't attach to it. That is why the recorder uses Choreographer plus frame-commit callbacks.

## 7. Automated benchmarking

✅ A new `benchmark` module (Macrobenchmark), run by `macrobenchmark.yml` on an emulator:
- `ShadeMotionBenchmark` measures `FrameTimingMetric`, which is FrameTimeline-based. It reports `frameOverrunMs` (time past each frame's deadline) and `frameDurationCpuMs`. Gestures are identical UiAutomator swipes, 8 iterations each, reported as min/median/max. It covers:
  - Balanced, Quality and Performance (warm),
  - Balanced cold (preloading off),
  - Balanced with blur off and blur full,
  - broadcast open plus Back.
- `ShadeLifecycleTest` covers drag open and swipe close, Back, Home, rapid cycling, hidden-touch pass-through, keyguard, and overlay permission revoked/restored.
- `BaselineProfileGenerator` records a real baseline and startup profile from open, scroll, close and settings.

The benchmarks use a `benchmark` build type equivalent to release (same R8, resources, profile and key). Emulator numbers are for regression detection only.

## 8. Production

- Baseline profile: the 1.1 file was hand-written (53 lines). It is now generated (see 7). 🔍 The generated profile is committed after review.
- `profileable` release builds, so Perfetto, Macrobenchmark and gfxinfo can profile them over adb. This grants nothing to other apps.
- Binder on the open path: none left (1.1).
- Caching: app icons and labels (1.1); notification large icons ✅ cached per notification revision.
- Idle: hidden windows don't vote for a refresh rate. The strips never request one. No wake locks. The lifecycle stays CREATED while hidden (no recomposition). 🔍 Diagnostics and the emulator benchmark record idle CPU and memory.

## 9. Release management

| Channel | Source | Download |
|---|---|---|
| Stable | `main` / tag `v1.1.0` | Release "Luma Shade 1.1.0" (marked Latest) |
| Beta | `exp/1.2` | Pre-release `v1.2.0-beta.N`; never replaces stable |

Version codes are minutes since the epoch, so every build installs as an update. **Rolling back:** run `release.yml` on the older tag (for example `v1.1.0`, version `1.1.0-rollback`). It gets a newer version code and installs over the beta, keeping settings. No uninstall is needed, so Android's downgrade restriction never applies.
