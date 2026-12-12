### Benchmark: develop-debug

| Scenario | Frames | >16 ms % | >33 ms % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|---|
| open (broadcast) | 65 | 96.9 | 89.2 | 93 | 250 | 1350 |
| close (Back) | 88 | 94.3 | 90.9 | 65 | 129 | 200 |
| drag open | 122 | 99.2 | 95.1 | 61 | 117 | 150 |
| swipe-up close | 115 | 97.4 | 78.3 | 44 | 73 | 101 |
| rapid open/close | 154 | 98.7 | 90.9 | 53 | 89 | 133 |

- Trigger → first frame (median of 8): 233.8 ms
- Trigger → opening settled (median): 539.7 ms
- PSS after test: 84.1 MB · idle CPU ticks/30 s: 3 · crashes: 0
