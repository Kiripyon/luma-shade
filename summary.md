### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| broadcastOpenBackBalancedWarm | 112.0 | 144.9 | 147.4 | 171.6 | 89.6 | 106.5 | 115.9 | 3.0 (3.0–10.0) |
| dragBalancedBlurFull | 58.6 | 144.2 | 177.0 | 261.8 | 60.8 | 111.3 | 178.8 | 178.0 (172.0–181.0) |
| dragBalancedBlurOff | 47.7 | 110.0 | 136.2 | 184.4 | 51.6 | 89.7 | 139.3 | 174.5 (169.0–181.0) |
| dragBalancedCold | 64.8 | 163.5 | 214.4 | 403.3 | 63.5 | 122.3 | 276.3 | 179.0 (173.0–183.0) |
| dragBalancedWarm | 63.3 | 150.7 | 190.1 | 301.3 | 61.4 | 115.1 | 183.4 | 178.5 (175.0–183.0) |
| dragPerformanceWarm | 63.5 | 149.1 | 190.9 | 336.6 | 60.3 | 111.4 | 247.7 | 177.0 (176.0–180.0) |
| dragQualityWarm | 80.3 | 161.3 | 214.7 | 330.3 | 72.9 | 117.1 | 202.9 | 183.5 (176.0–187.0) |
