### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values

frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.

| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |
|---|---|---|---|---|---|---|---|---|
| engineFull_compose | 17.4 | 78.2 | 105.1 | 172.1 | 29.6 | 72.2 | 131.6 | 158.0 (155.0–222.0) |

### Engine CPU / memory (from logcat)

- full,cpu_ticks_per_iteration=286,idle_cpu_ticks_20s=3,pss_kb=43052
