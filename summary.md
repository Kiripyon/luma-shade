### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 89.7 | 166.8 | 177.9 | 218.2 | 70.8 | 119.9 | 155.9 | 3.0 (3.0–14.0) |
| dragBalancedBlurFull | 31.4 | 101.0 | 116.8 | 210.0 | 39.9 | 83.4 | 133.0 | 180.0 (176.0–182.0) |
| dragBalancedBlurOff | 28.0 | 83.6 | 116.9 | 208.7 | 35.8 | 72.0 | 139.7 | 172.5 (170.0–181.0) |
| dragBalancedCold | 32.6 | 104.2 | 127.1 | 213.9 | 39.8 | 82.5 | 157.3 | 181.0 (178.0–186.0) |
| dragBalancedWarm | 44.8 | 118.6 | 154.0 | 270.9 | 48.5 | 97.3 | 170.1 | 180.0 (171.0–184.0) |
| dragPerformanceWarm | 30.5 | 97.0 | 124.8 | 191.5 | 38.1 | 77.0 | 131.9 | 173.0 (171.0–176.0) |
| dragQualityWarm | 54.3 | 121.8 | 140.4 | 246.2 | 54.5 | 96.1 | 148.6 | 187.5 (184.0–190.0) |
| dragQualityWarm | 54.3 | 121.8 | 140.4 | 246.2 | 54.5 | 96.1 | 148.6 | 187.5 (184.0–190.0) |
