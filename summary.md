### Benchmark: develop-release

| Scenario | Frames | >16 ms % | >33 ms % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|---|
| open (broadcast) | 52 | 100.0 | 98.1 | 150 | 300 | 1450 |
| close (Back) | 58 | 100.0 | 98.3 | 93 | 150 | 200 |
| drag open | 86 | 100.0 | 97.7 | 89 | 250 | 300 |
| swipe-up close | 76 | 98.7 | 93.4 | 81 | 250 | 500 |
| rapid open/close | 117 | 98.3 | 93.2 | 77 | 150 | 150 |

- Trigger → first frame (median of 8): 498.2 ms
- Trigger → opening settled (median): 712.1 ms
- PSS after test: 45.9 MB · idle CPU ticks/30 s: 1 · crashes: 0
