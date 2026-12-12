### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| dragPerformanceWarm | 62.6 | 161.1 | 215.4 | 350.9 | 61.2 | 118.3 | 244.3 | 174.0 (172.0–180.0) |
