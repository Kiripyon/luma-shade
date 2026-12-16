### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 98.2 | 132.7 | 146.5 | 258.7 | 78.9 | 107.2 | 206.0 | 16.5 (3.0–34.0) |
| dragBalancedBlurFull | 48.2 | 117.6 | 142.4 | 212.6 | 52.0 | 95.2 | 144.5 | 178.5 (175.0–184.0) |
| dragBalancedBlurOff | 31.2 | 90.2 | 114.1 | 190.4 | 38.5 | 76.7 | 139.3 | 174.0 (169.0–179.0) |
| dragBalancedCold | 53.3 | 129.8 | 156.5 | 231.8 | 54.7 | 104.0 | 168.4 | 183.0 (181.0–185.0) |
| dragBalancedWarm | 56.2 | 157.5 | 209.1 | 368.3 | 55.7 | 116.7 | 263.4 | 179.5 (175.0–181.0) |
| dragPerformanceWarm | 38.7 | 105.3 | 144.7 | 219.7 | 42.9 | 84.6 | 155.1 | 174.5 (171.0–186.0) |
| dragQualityWarm | 71.9 | 139.5 | 170.9 | 256.8 | 66.4 | 107.1 | 166.5 | 186.0 (181.0–190.0) |
| dragQualityWarm | 71.9 | 139.5 | 170.9 | 256.8 | 66.4 | 107.1 | 166.5 | 186.0 (181.0–190.0) |
