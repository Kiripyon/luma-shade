### Benchmark: baseline-1.0-debug

| Scenario | Frames | >16 ms % | >33 ms % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|---|
| open (broadcast) | 44 | 100.0 | 100.0 | 150 | 550 | 1650 |
| close (Back) | 29 | 100.0 | 96.6 | 89 | 300 | 400 |
| drag open | 34 | 100.0 | 100.0 | 117 | 200 | 200 |
| swipe-up close | 54 | 100.0 | 94.4 | 89 | 150 | 450 |
| rapid open/close | 45 | 100.0 | 97.8 | 101 | 150 | 200 |

- Trigger → first frame (median of 8): 516.2 ms
- Trigger → opening settled (median): 735.1 ms
- PSS after test: 100.2 MB · idle CPU ticks/30 s: 3 · crashes: 0
