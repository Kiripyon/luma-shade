### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| dragPerformanceWarm | 34.3 | 104.2 | 148.2 | 272.3 | 40.6 | 83.0 | 197.9 | 175.0 (173.0–180.0) |
