### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| dragPerformanceWarm | 41.7 | 125.9 | 161.5 | 419.4 | 45.7 | 88.6 | 243.8 | 175.5 (170.0–183.0) |
