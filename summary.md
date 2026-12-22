### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 31.1 | 150.4 | 159.3 | 186.1 | 45.2 | 108.7 | 137.8 | 15.5 (15.0–17.0) |
| dragBalancedBlurFull | 79.3 | 155.6 | 183.3 | 365.6 | 70.8 | 118.9 | 187.2 | 215.0 (205.0–216.0) |
| dragBalancedBlurOff | - | - | - | - | - | - | - | - |
| dragBalancedCold | 90.8 | 176.6 | 225.9 | 373.1 | 78.2 | 130.5 | 247.9 | 215.0 (211.0–224.0) |
| dragBalancedWarm | 98.6 | 193.6 | 250.4 | 461.1 | 83.9 | 146.5 | 282.5 | 217.0 (204.0–222.0) |
| dragPerformanceWarm | 67.9 | 149.4 | 224.9 | 351.0 | 65.3 | 112.1 | 261.5 | 174.5 (171.0–185.0) |
| dragQualityWarm | 102.4 | 179.0 | 223.1 | 347.9 | 84.4 | 131.6 | 217.0 | 223.0 (218.0–227.0) |
| dragQualityWarm | 102.4 | 179.0 | 223.1 | 347.9 | 84.4 | 131.6 | 217.0 | 223.0 (218.0–227.0) |
