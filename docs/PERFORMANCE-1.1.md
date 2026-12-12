# Luma Shade 1.1 — Fluid Update: audit, plan and test notes

## 1. Audit of the 1.0 source

Findings below come from reading the code, plus emulator measurements (section 4).
No physical-device profiling was possible, because no phone was attached to the build environment.

| # | Area | Finding (1.0) | Impact |
|---|------|---------------|--------|
| A1 | Build | CI shipped the **debug** APK (no R8, debuggable, Compose debug checks). | Slower UI code everywhere. |
| A2 | Overlay lifecycle | A new `ComposeView`, lifecycle and full composition were created on **every** open. They were destroyed 145 ms after every close (`delay(145L)`). | Cold start on each swipe; fixed delay after close. |
| A3 | Gestures | The capture strips waited for 14 dp of travel, then fired `open()`. The panel then ran a fixed `slideInVertically` animation that **did not follow the finger**. | Laggy, "detached" feel. |
| A4 | In-panel gestures | `dragOffset` was read during composition (scrim alpha, scale, handle width/alpha), so every drag frame recomposed the root. Each pointer event launched a coroutine. The `pointerInput` restarted whenever the notification count changed. | Per-frame recomposition and allocation. |
| A5 | Timers / lockouts | 120 ms "settle" windows blocked Back, scrim taps and the first panel touch. There was a 145 ms remove delay. Panel dismissal used zone heuristics (header 72 dp / bottom 80 dp / edge 28 dp). | Ignored input; unpredictable dismissal. |
| A6 | Dismissal | Home/Recents, Back, a11y events and notification launches each called `close()` or `hide()` independently. There was no single state, so close paths could overlap. Home detection hard-coded two launcher packages. | Competing animations; missed Home on other launchers. |
| A7 | Main thread on open | `open()` ran inline: the brightness settings read, `getActiveSessions` and a full notification re-scan. The re-scan re-processes every notification and re-sorts/emits the list once per notification (N emissions) on the main thread. | Work in the same frame as the swipe. |
| A8 | Recomposition | While music played, the shade-wide `ShadeState` was rewritten every second (media position ticker), and `ShadeRoot` reads the whole state. | Whole-shade recomposition once a second. |
| A9 | Battery | Both always-visible capture strips set `preferredRefreshRate` to the display maximum. | A visible window votes for 120 Hz all day. |
| A10 | Blur | `FLAG_BLUR_BEHIND` at full radius was applied at window creation for the whole open/close. It wasn't adapted to gestures, and there was no user control. | Fixed GPU cost during motion. |
| A11 | Icons | Each notification card looked up its app label on the main thread and re-decoded its app icon every time it was composed. | Jank when scrolling or reopening. |
| A12 | Touch blocking | The accessibility capture strip (above all windows) stayed visible while the shade was open. That made the top ~20 dp of the panel untouchable. | Dead zone on the header. |
| A13 | Foldable | Capture-strip height was computed once. Nothing reacted to fold/unfold. The panel stretched across the inner display. | Wrong hit areas after folding; wide layout. |

## 2. Plan (priority order) and what was done

1. **Single motion/dismissal state machine** (A3, A5, A6). Done: `ShadeMotionController` has the phases HIDDEN, DRAGGING, OPENING, OPEN and CLOSING. It holds one progress value and is the only code allowed to start an animation. Release velocity seeds the springs, and any new touch interrupts them. Duplicate dismiss requests are ignored.
2. **Persistent overlay** (A2). Done: the window and composition are created once (preloaded at service start).
   - Hidden means the view is INVISIBLE (no input, surface or refresh-rate vote) and the lifecycle is CREATED, so nothing collects or recomposes.
   - Opening just flips visibility. If the process is killed, `START_STICKY` restarts the service and preloads again.
3. **Finger tracking** (A3, A4). Done: the strips use the platform touch slop, then track 1:1 (the panel's bottom edge sits under the finger). Panel motion is a `graphicsLayer` transform that reads progress only in layer/draw lambdas.
   - Scrolling vs dismissal goes through nested scroll: the list scrolls first, and only the remainder moves the panel.
   - Edge back swipes are left to the system's Back gesture.
4. **Dismissal sources** (A6). All of these go through `motion.dismiss(reason)`:
   - `CLOSE_SYSTEM_DIALOGS` (home, recents, assist), plus a11y home/recents events using launcher packages resolved from the system.
   - The Home/Recents keys on key-down.
   - Screen off (instant).
   - Losing window focus to another window.
   - Notification launch.
   - Back. A Back press is ignored only if its key-down happened before the shade appeared; there is no timer.
5. **Main-thread work off the open path** (A7, A8, A11). Done: open-time refreshes are deferred or moved to IO, and the notification re-scan is throttled to once per 30 s. The media position ticks inside the media card, and app labels and icons are cached.
6. **Release build** (A1). Done: R8 plus resource shrinking, and `profileinstaller` so the bundled baseline profile is installed. `Log.v/d` are stripped. Signing uses the existing key, so updates install over 1.0.
7. **Blur and refresh rate** (A9, A10). Done: blur follows the panel in quantised steps (Quality 6, Balanced 3, Performance only once settled). It uses a tinted fallback when blur is off or unavailable. The strips no longer vote for a refresh rate; the shade asks for the current panel's maximum only while visible.
8. **Foldable** (A13). Done: the strip and blocker heights and the refresh rate are recomputed on configuration change without recreating windows. On wide screens (≥ 720 dp) the panel is capped at 720 dp, centred, with rounded corners.
9. **Settings → Performance & Motion**. Done:
   - Quality / Balanced / Performance presets.
   - Individual controls: animation duration, blur intensity, preloading, high refresh rate and reduced motion.

Not changed (reasons):
- The rest of the UI stays in Compose. Nothing measured points to Views being needed.
- `ShadeState` was not split into many flows. The per-frame paths no longer read it, so the risk outweighed the gain.

## 3. Requires testing on the Pixel 11 Pro Fold (Android 17)

These can't be checked on an emulator:

- **Home gesture dismissal.** It depends on Android 17 still delivering `CLOSE_SYSTEM_DIALOGS` (reason `homekey`/`recentapps`) to apps, or on the accessibility service seeing the launcher window. Test both with and without the accessibility service enabled.
- **Recents swipe-and-hold, Back gesture from both edges, and the 3-button nav keys.**
- **Lock/power button closes instantly; unlock shows no shade.**
- **Opening an app from a notification**, including one that needs unlocking.
- **120 Hz.** Check with *Developer options → Show refresh rate*: 120 while the shade is visible, and the system's normal behaviour when hidden.
- **Blur:** quality at each preset, with battery saver on (blur turns off, so the tint must look right), and frame pacing while dragging.
- **Fold/unfold with the shade open and closed**, rotation on the inner display, and the outer-display cutout.
- **Notification list:** scroll vs. swipe-up dismiss with short and long lists, plus Together mode (QS collapse, then swipe up to close).
- **Rapid repeated open/close from the status bar.**
- **Idle battery after a day.** The service should show no wakeups attributable to Luma Shade beyond notifications.
- **Memory with preloading on vs. off.**

## 4. Measurements

All figures are from GitHub-hosted emulators: Android 15, 768×1280, software rendering (SwiftShader) on 2 vCPUs. Every frame exceeds the 8.33 ms / 16.7 ms budgets there, so use them only to compare 1.0 against 1.1. They are not phone numbers. See `.github/workflows/benchmark.yml` and the `bench-results/*` branches.

Release builds, same script and emulator profile. Each line is a single run, and two runs of identical code differed by up to ~40%, so treat small differences as noise.

| Scenario (p50 frame time, ms) | 1.0 run A | 1.1 run A | 1.0 run B | 1.1 run B |
|---|---|---|---|---|
| Open (broadcast) | 200 | 117 | 150 | 150 |
| Close (Back) | 109 | 89 | 65 | 93 |
| Drag open | 109 | 69 | 101 | 89 |
| Swipe-up close | 89 | 53 | 65 | 81 |
| Rapid open/close | 97 | 65 | 85 | 77 |
| Frames rendered, all scenarios | 201 | 457 | 231 | 389 |
| Trigger → first frame (median) | 633 | 442 | 507 | 498 |
| PSS after test (MB) | 57.8 | 47.4 | 52.4 | 45.9 |

What the emulator does show:
- 1.1 draws roughly 1.7 to 2.3 times as many frames during the same gestures. The panel now animates continuously with the finger and springs, instead of jumping.
- 1.1 is never slower to open, despite keeping its window warm.
- Memory after the test is a little lower (release vs. release).
- Idle CPU over 30 s was 0 to 2 ticks for both versions.
- No crashes in any run, including R8 release builds.
- Home and Back closed the shade in every run, with the launcher holding focus afterwards.

What it cannot show: real 120 Hz frame pacing and touch-to-photon latency. Those need the phone (see section 3). Run A is `bench-results/11-release` (1.0) vs `13-release` (1.1). Run B is `15-release` vs `17-release`, where the swipe-up close starts on the panel handle.
