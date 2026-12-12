### Benchmark: develop-release

| Scenario | Frames | >16 ms % | >33 ms % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|---|
| open (broadcast) | 46 | 100.0 | 100.0 | 300 | 1250 | 2550 |
| close (Back) | 0 | - | - | - | - | - |
| drag open | 0 | - | - | - | - | - |
| swipe-up close | 0 | - | - | - | - | - |
| rapid open/close | 24 | 100.0 | 87.5 | 81 | 400 | 800 |

- Trigger → first frame (median of 0): None ms
- Trigger → opening settled (median): None ms
- PSS after test: 59.4 MB · idle CPU ticks/30 s: 0 · crashes: 0
