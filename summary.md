### Benchmark: develop-diag-debug

| Scenario | Frames | >16 ms % | >33 ms % | p50 ms | p90 ms | p99 ms |
|---|---|---|---|---|---|---|
| open (broadcast) | 49 | 98.0 | 95.9 | 150 | 550 | 800 |
| close (Back) | 63 | 96.8 | 92.1 | 93 | 150 | 350 |
| drag open | 91 | 100.0 | 96.7 | 101 | 150 | 300 |
| swipe-up close | 86 | 100.0 | 95.3 | 77 | 200 | 350 |
| rapid open/close | 96 | 100.0 | 97.9 | 97 | 150 | 250 |

- Trigger → first frame (median of 8): 473.1 ms
- Trigger → opening settled (median): 680.5 ms
- PSS after test: 81.3 MB · idle CPU ticks/30 s: 7 · crashes: 0
