### Benchmark: develop-debug

| Scenario | Frames | Janky % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|
| open-back | 82 | 100.0 | 162.6 | 633.5 | 72904369017.3 |
| drag | 175 | 100.0 | 102.7 | 147.1 | 219.8 |
| rapid | 109 | 100.0 | 98.6 | 152.3 | 248.7 |

- Trigger → first frame (median of 8): 543.8 ms
- Trigger → open animation settled (median): 651.0 ms
- PSS after test: 88.7 MB · idle CPU ticks/30 s: 5 · crashes: 0
