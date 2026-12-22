### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 73.0 | 93.9 | 101.4 | 115.9 | 64.6 | 77.2 | 97.4 | 31.5 (18.0–41.0) |
| dragBalancedBlurFull | 25.5 | 97.7 | 119.0 | 223.1 | 35.1 | 79.7 | 135.8 | 208.0 (202.0–216.0) |
| dragBalancedBlurOff | 15.6 | 76.5 | 96.7 | 194.5 | 27.1 | 67.3 | 118.2 | 176.5 (174.0–183.0) |
| dragBalancedCold | 34.2 | 107.0 | 127.3 | 200.0 | 40.1 | 83.4 | 128.4 | 212.5 (206.0–219.0) |
| dragBalancedWarm | 40.9 | 119.6 | 159.2 | 269.4 | 44.8 | 92.2 | 162.3 | 210.5 (202.0–215.0) |
| dragPerformanceWarm | 19.1 | 80.3 | 108.2 | 253.0 | 29.3 | 70.7 | 140.8 | 173.5 (171.0–186.0) |
| dragQualityWarm | 53.7 | 115.5 | 142.6 | 237.2 | 54.1 | 92.1 | 149.9 | 222.0 (212.0–227.0) |
| dragQualityWarm | 53.7 | 115.5 | 142.6 | 237.2 | 54.1 | 92.1 | 149.9 | 222.0 (212.0–227.0) |
