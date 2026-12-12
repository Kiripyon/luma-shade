### Benchmark: baseline-1.0-release

| Scenario | Frames | >16 ms % | >33 ms % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|---|
| open (broadcast) | 38 | 100.0 | 100.0 | 200 | 800 | 1150 |
| close (Back) | 29 | 100.0 | 93.1 | 109 | 150 | 200 |
| drag open | 32 | 100.0 | 100.0 | 109 | 150 | 300 |
| swipe-up close | 54 | 100.0 | 100.0 | 89 | 200 | 600 |
| rapid open/close | 48 | 100.0 | 97.9 | 97 | 250 | 300 |

- Trigger → first frame (median of 8): 632.5 ms
- Trigger → opening settled (median): 772.5 ms
- PSS after test: 57.8 MB · idle CPU ticks/30 s: 0 · crashes: 0
