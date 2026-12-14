### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 101.7 | 149.4 | 160.9 | 218.0 | 82.8 | 114.8 | 145.6 | 15.0 (2.0–19.0) |
| dragBalancedBlurFull | 47.3 | 131.6 | 162.9 | 283.4 | 51.8 | 102.6 | 174.7 | 177.0 (173.0–183.0) |
| dragBalancedBlurOff | 32.0 | 88.0 | 108.9 | 188.9 | 39.6 | 74.4 | 142.4 | 175.0 (168.0–178.0) |
| dragBalancedCold | 49.0 | 126.3 | 156.7 | 251.2 | 51.0 | 99.8 | 156.3 | 180.5 (177.0–185.0) |
| dragBalancedWarm | 53.8 | 138.5 | 179.6 | 310.0 | 54.5 | 109.4 | 195.1 | 176.5 (174.0–180.0) |
| dragPerformanceWarm | 28.2 | 90.5 | 113.7 | 213.8 | 36.5 | 75.7 | 128.8 | 179.0 (170.0–183.0) |
| dragQualityWarm | 65.2 | 139.0 | 165.5 | 258.9 | 63.7 | 105.3 | 170.8 | 186.0 (181.0–188.0) |
| dragQualityWarm | 65.2 | 139.0 | 165.5 | 258.9 | 63.7 | 105.3 | 170.8 | 186.0 (181.0–188.0) |
