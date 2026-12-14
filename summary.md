### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| dragPerformanceWarm | 58.2 | 155.2 | 211.9 | 447.2 | 58.4 | 108.8 | 285.6 | 173.5 (168.0–178.0) |
