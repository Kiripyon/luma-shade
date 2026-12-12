### Benchmark: baseline-1.0-release

| Scenario | Frames | >16 ms % | >33 ms % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|---|
| open (broadcast) | 39 | 100.0 | 100.0 | 150 | 850 | 1050 |
| close (Back) | 30 | 100.0 | 93.3 | 65 | 117 | 150 |
| drag open | 33 | 100.0 | 97.0 | 101 | 150 | 350 |
| swipe-up close | 73 | 100.0 | 91.8 | 65 | 150 | 600 |
| rapid open/close | 56 | 100.0 | 100.0 | 85 | 150 | 250 |

- Trigger → first frame (median of 8): 506.6 ms
- Trigger → opening settled (median): 644.7 ms
- PSS after test: 52.4 MB · idle CPU ticks/30 s: 0 · crashes: 0
