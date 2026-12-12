# Engine comparison results

## Emulator, run 1 (Macrobenchmark `EngineComparisonBenchmark`, Balanced, warm)

Setup: Android 15 emulator, 768×1280, software rendering, release-equivalent `benchmark` build.

Each iteration is three cycles of:
1. identical drag open,
2. list scroll,
3. handle swipe close.

There were 8 iterations per engine. `frameOverrunMs` is from FrameTimeline: below 0 means a frame beat its deadline, above 0 means it was late by that many ms.

| Engine | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | frames/iteration |
|---|---|---|---|---|---|---|---|
| A — Compose prototype | **23.3** | **77.5** | **93.8** | **124.1** | **32.5** | **73.6** | 164.5 |
| B — native Views | 56.5 | 115.5 | 125.9 | 153.8 | 59.7 | 95.3 | 209.5 |
| C — SurfaceControl | 29.1 | 97.9 | 115.9 | 152.9 | 37.3 | 84.6 | 118.0 |
| Full 1.2 shade (Compose) | 36.8 | 135.4 | 183.5 | 287.1 | 44.5 | 103.7 | 156.0 |

How to read this:
- Every engine misses deadlines on a software-rendered emulator, so only the relative order is meaningful.
- On this run, **Compose (A) was best**, SurfaceControl (C) was close, and **native Views (B) was worst**.
- C needs the fewest app frames, because SurfaceFlinger moves the panel without the app redrawing it. That is its potential advantage on real hardware.
- A vs Full shows that content weight, not the toolkit, separates the minimal prototype from the full shade. The full shade carries media, categories, the pager and many more layers.
- One run is not conclusive. Repeat runs and phone recordings decide.

Lifecycle regression tests passed 7/7 on this branch: drag/swipe, Back, Home, rapid cycling, hidden-touch pass-through, keyguard, and overlay permission revoked.

## On the Pixel Fold (to fill in)

For each engine, record about one minute of normal use with Developer diagnostics and share the reports:
- drags,
- flicks,
- QS expand,
- scrolling,
- Home and Back,
- inner and outer screens.
