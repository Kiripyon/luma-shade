### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| engineA_compose | 23.3 | 77.5 | 93.8 | 124.1 | 32.5 | 73.6 | 104.2 | 164.5 (151.0–189.0) |
| engineB_views | 56.5 | 115.5 | 125.9 | 153.8 | 59.7 | 95.3 | 125.6 | 209.5 (180.0–218.0) |
| engineC_surface | 29.1 | 97.9 | 115.9 | 152.9 | 37.3 | 84.6 | 123.2 | 118.0 (114.0–120.0) |
| engineFull_compose | 36.8 | 135.4 | 183.5 | 287.1 | 44.5 | 103.7 | 216.5 | 156.0 (151.0–218.0) |
