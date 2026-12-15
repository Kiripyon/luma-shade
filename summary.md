### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 85.3 | 101.6 | 116.5 | 174.5 | 71.9 | 89.5 | 129.7 | 3.0 (3.0–13.0) |
| dragBalancedBlurFull | 36.1 | 101.6 | 118.2 | 179.8 | 43.6 | 83.6 | 128.3 | 179.0 (173.0–184.0) |
| dragBalancedBlurOff | 28.2 | 84.5 | 101.6 | 205.8 | 35.2 | 73.0 | 135.8 | 177.0 (173.0–183.0) |
| dragBalancedCold | 40.3 | 111.2 | 138.5 | 210.0 | 42.8 | 90.5 | 162.9 | 180.5 (175.0–183.0) |
| dragBalancedWarm | 42.1 | 121.7 | 160.7 | 256.7 | 46.3 | 99.0 | 185.5 | 180.5 (177.0–185.0) |
| dragPerformanceWarm | 38.4 | 105.4 | 131.0 | 206.8 | 43.6 | 85.6 | 146.5 | 175.5 (174.0–181.0) |
| dragQualityWarm | 51.4 | 112.9 | 136.0 | 215.2 | 54.4 | 91.7 | 138.8 | 188.5 (181.0–192.0) |
| dragQualityWarm | 51.4 | 112.9 | 136.0 | 215.2 | 54.4 | 91.7 | 138.8 | 188.5 (181.0–192.0) |
