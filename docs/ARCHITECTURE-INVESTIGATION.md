# Alternative shade architecture investigation

Branch: `experimental/native-shade-engine` (based on 1.2; never merged into stable without phone testing).

## 1. What AOSP SystemUI does, and what we can borrow

| SystemUI concept | What it does | Borrowed? |
|---|---|---|
| **Scene framework ("Flexiglass", `SceneContainer`)** | The modern shade is a graph of scenes and overlays rendered by the Compose `SceneTransitionLayout`. User actions map to target scenes, and transitions are defined separately from content. | ✅ Same split: content (ShadeRoot / prototypes) is separate from motion (`ShadeMotionController`, `ShadePhysics`). Google's own direction for the shade is **Compose**, so Compose is not disqualifying. |
| **`NotificationPanelViewController` / `PanelViewController`** | Expansion is a single fraction driven by touch. On release, `flingExpands()` uses velocity when it is above a minimum, otherwise "expanded fraction > 0.5". `FlingAnimationUtils` continues at the finger's velocity. | ✅ `ShadePhysics.shouldOpenOnRelease` uses velocity first, then position, with directional thresholds. Release velocity seeds the spring, and retargeting keeps velocity. |
| **`NotificationStackScrollLayout` (NSSL)** | A custom ViewGroup. The panel intercepts vertical drags when the stack can't scroll further, so the stack scrolls first and the panel moves after. | ✅ Compose: nested-scroll leftovers go to the panel. Views (prototype B): `onInterceptTouchEvent` checks `canScrollVertically`. |
| **QS expansion (`QSAnimator`, `TouchAnimator`)** | Quick Settings expansion moves and fades views between pre-laid-out collapsed and expanded positions; no relayout per frame. | ✅ Prototypes A and B: both QS states are laid out once; expansion changes only alpha and translation. (The full shade still uses `animateContentSize`; see 1.2 audit.) |
| **Hardware-accelerated panel motion** | Panel expansion is applied through view properties, clipping and translation on RenderNodes. | ✅ Every engine moves the panel with RenderNode or graphics-layer properties, or with SurfaceControl transactions (C). |
| **Privileged parts** | `StatusBarWindowController`, `NotificationShadeWindow` (TYPE_NOTIFICATION_SHADE), and input monitors / pilfering for status-bar swipes. | ⛔ Not available to apps. The overlay window and capture strip remain the only supported path. |

## 2. Surface options

| Option | Input latency | Visibility changes | Frame pacing | Lifecycle | Touch | Foldable | Idle cost | Android 17 | Verdict |
|---|---|---|---|---|---|---|---|---|---|
| **WindowManager overlay (current)** | Direct `MotionEvent` to our window | One relayout per open or close | Normal app pipeline | Simple; survives config changes | Normal | Resizes with display | None while `INVISIBLE` | Supported (SYSTEM_ALERT_WINDOW) | Baseline |
| **SurfaceControlViewHost inside the overlay (prototype C)** | Same window gets the touch first; content touches go to an embedded window | Same as above (still needs the overlay window) | Motion = `Transaction.setPosition/setAlpha` straight to SurfaceFlinger, no app redraw | Extra host and package to manage; host must be rebuilt on display change | Embedded window takes focus on touch | Needs relayout of the host on size change | Same as overlay | API 30+, supported | **Prototyped**; measure |
| **SurfaceControl without SCVH** (own buffer layers) | — | — | We would have to render into buffers ourselves (no View/Compose) | Very complex | No input without an embedded window | — | — | Supported but low-level | ⛔ Not worth it: you'd rewrite a UI toolkit |
| **Accessibility overlay (TYPE_ACCESSIBILITY_OVERLAY)** for the whole shade | Same | Same | Same pipeline | Only exists while the accessibility service is enabled | Sits above the status bar, so it can catch swipes from the very top | Same | Same | Supported, but Play/OEM scrutiny of accessibility use | Not prototyped. Already used for the capture strip only; moving the shade there adds a hard dependency on accessibility for no rendering gain. |

Neither the surface type nor the toolkit changes the two biggest costs:
- the overlay window's visibility relayout (once per open), and
- window blur (SurfaceFlinger work proportional to the radius).

## 3. Prototypes (identical content and motion controller)

The content is the same in all three:
- clock and date,
- six Quick Settings buttons, which expand into a 2×3 grid of wide tiles,
- a brightness pill,
- real notification cards (list, tap to open, swipe to dismiss in B and C),
- a bottom handle,
- finger-tracked open and close, plus a QS expand/collapse drag.

| | Engine | Rendering | Motion per frame |
|---|---|---|---|
| A | Compose | ComposeView, LazyColumn | `graphicsLayer` reads progress (no recomposition) |
| B | Native Views | Custom-drawn tiles, RecyclerView, TextClock | `translationY/alpha` set from a synchronous controller listener (RenderNode properties) |
| C | SurfaceControl | B's views inside SurfaceControlViewHost | `SurfaceControl.Transaction` position/alpha (falls back to moving the SurfaceView if the package's SurfaceControl isn't accessible) |
| — | Full | The complete 1.2 Compose shade | Same as A |

Switch engines in **Settings → Developer diagnostics → Shade engine (experimental)**. The change takes effect the next time the shade opens. Diagnostics reports record which engine was active.

## 4. Measurements

See `docs/ENGINE-RESULTS.md` (emulator: FrameTimeline overruns, CPU per gesture, idle CPU, PSS). On-device comparison uses Developer diagnostics recordings, one per engine.

## 5. Decision rule

Migrate the full shade to another engine only if, on the Pixel Fold, it shows a clear improvement over A/Full in:
- frame-deadline misses during drags, and
- drag-input-to-frame latency.

It also has to feel better to you, and those gains must outweigh the cost of rewriting ~25k lines of working UI. Otherwise keep Compose and apply the specific patterns from section 1.
