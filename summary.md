### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 98.5 | 138.4 | 153.7 | 212.3 | 80.9 | 103.2 | 164.8 | 11.0 (3.0–19.0) |
| dragBalancedBlurFull | 45.6 | 120.2 | 140.0 | 186.0 | 51.9 | 99.5 | 139.5 | 176.0 (173.0–181.0) |
| dragBalancedBlurOff | - | - | - | - | - | - | - | - |
| dragBalancedCold | 54.1 | 127.6 | 145.9 | 183.6 | 55.3 | 102.6 | 138.7 | 178.5 (170.0–180.0) |
| dragBalancedWarm | 51.8 | 129.2 | 151.6 | 218.6 | 54.8 | 102.8 | 159.2 | 179.0 (176.0–181.0) |
| dragPerformanceWarm | 41.5 | 103.3 | 135.1 | 287.8 | 46.1 | 85.8 | 205.4 | 179.0 (173.0–180.0) |
| dragQualityWarm | 62.7 | 116.7 | 131.1 | 177.7 | 62.7 | 93.6 | 123.7 | 185.0 (181.0–188.0) |
