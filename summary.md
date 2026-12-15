### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 76.9 | 107.7 | 116.0 | 234.6 | 67.4 | 82.9 | 168.6 | 13.0 (11.0–37.0) |
| dragBalancedBlurFull | 25.8 | 97.1 | 124.7 | 268.9 | 35.1 | 82.2 | 167.6 | 178.5 (174.0–184.0) |
| dragBalancedBlurOff | 24.9 | 85.7 | 117.8 | 204.2 | 33.5 | 71.2 | 118.6 | 176.5 (173.0–179.0) |
| dragBalancedCold | 30.2 | 103.4 | 129.7 | 292.9 | 38.4 | 83.2 | 180.8 | 183.0 (180.0–186.0) |
| dragBalancedWarm | 38.3 | 116.2 | 147.3 | 299.9 | 44.4 | 93.4 | 206.1 | 178.5 (174.0–184.0) |
| dragPerformanceWarm | 23.5 | 86.5 | 114.1 | 209.0 | 32.2 | 71.8 | 132.8 | 175.0 (172.0–181.0) |
| dragQualityWarm | 52.0 | 119.7 | 142.9 | 214.7 | 53.7 | 94.7 | 145.7 | 188.5 (182.0–193.0) |
| dragQualityWarm | 52.0 | 119.7 | 142.9 | 214.7 | 53.7 | 94.7 | 145.7 | 188.5 (182.0–193.0) |
