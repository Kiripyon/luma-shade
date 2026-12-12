### Benchmark: develop-release

| Scenario | Frames | Janky % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|
| open-back | 126 | 100.0 | 133.7 | 216.6 | 468.3 |
| drag | 179 | 98.9 | 93.9 | 136.3 | 184.3 |
| rapid | 119 | 100.0 | 83.8 | 118.9 | 150.6 |

- Trigger → first frame (median of 0): None ms
- Trigger → open animation settled (median): None ms
- PSS after test: 43.5 MB · idle CPU ticks/30 s: 3 · crashes: 0
