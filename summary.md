### Benchmark: develop-release

| Scenario | Frames | >16 ms % | >33 ms % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|---|
| open (broadcast) | 62 | 98.4 | 96.8 | 117 | 200 | 1000 |
| close (Back) | 67 | 95.5 | 88.1 | 89 | 150 | 250 |
| drag open | 109 | 100.0 | 94.5 | 69 | 117 | 200 |
| swipe-up close | 92 | 94.6 | 88.0 | 53 | 89 | 121 |
| rapid open/close | 127 | 97.6 | 90.6 | 65 | 113 | 150 |

- Trigger → first frame (median of 8): 442.0 ms
- Trigger → opening settled (median): 609.4 ms
- PSS after test: 47.4 MB · idle CPU ticks/30 s: 2 · crashes: 0
