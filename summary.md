### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 111.9 | 147.5 | 170.5 | 220.7 | 87.9 | 123.4 | 180.9 | 11.5 (3.0–18.0) |
| dragBalancedBlurFull | 65.2 | 151.3 | 189.3 | 312.8 | 63.3 | 114.0 | 192.2 | 176.0 (171.0–184.0) |
| dragBalancedBlurOff | 45.2 | 110.9 | 143.1 | 230.4 | 49.3 | 89.6 | 162.9 | 173.5 (169.0–177.0) |
| dragBalancedCold | 67.3 | 157.4 | 204.2 | 312.7 | 64.3 | 117.1 | 194.1 | 180.0 (178.0–182.0) |
| dragBalancedWarm | 74.5 | 176.2 | 226.7 | 377.1 | 68.1 | 129.6 | 271.3 | 178.0 (175.0–182.0) |
| dragPerformanceWarm | 53.1 | 121.7 | 150.9 | 253.3 | 54.5 | 95.5 | 174.4 | 176.0 (172.0–178.0) |
| dragQualityWarm | 79.6 | 153.3 | 210.8 | 318.4 | 71.6 | 117.2 | 232.0 | 184.5 (183.0–186.0) |
| dragQualityWarm | 79.6 | 153.3 | 210.8 | 318.4 | 71.6 | 117.2 | 232.0 | 184.5 (183.0–186.0) |
