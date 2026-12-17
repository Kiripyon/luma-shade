### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 83.8 | 121.4 | 138.5 | 144.0 | 72.8 | 99.3 | 138.5 | 5.0 (3.0–14.0) |
| dragBalancedBlurFull | 33.4 | 97.8 | 111.9 | 186.8 | 41.3 | 80.4 | 125.7 | 177.5 (171.0–181.0) |
| dragBalancedBlurOff | 27.1 | 86.3 | 114.5 | 229.3 | 35.3 | 71.7 | 137.3 | 174.0 (171.0–177.0) |
| dragBalancedCold | 38.5 | 104.5 | 129.1 | 220.6 | 44.2 | 85.6 | 141.4 | 183.0 (178.0–188.0) |
| dragBalancedWarm | 41.3 | 112.4 | 147.2 | 315.2 | 44.8 | 92.5 | 231.2 | 180.0 (176.0–182.0) |
| dragPerformanceWarm | 31.9 | 87.5 | 109.2 | 183.2 | 39.2 | 74.7 | 128.3 | 172.5 (169.0–180.0) |
| dragQualityWarm | 49.1 | 99.7 | 121.6 | 210.0 | 52.7 | 83.1 | 131.0 | 188.5 (182.0–193.0) |
| dragQualityWarm | 49.1 | 99.7 | 121.6 | 210.0 | 52.7 | 83.1 | 131.0 | 188.5 (182.0–193.0) |
