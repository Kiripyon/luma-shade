#!/usr/bin/env python3
"""Summarise Macrobenchmark benchmarkData.json files into a markdown table."""
import glob, json, sys

out = sys.argv[1] if len(sys.argv) > 1 else "macro-out"
rows = []
for path in glob.glob(f"{out}/**/*benchmarkData.json", recursive=True):
    data = json.load(open(path))
    for b in data.get("benchmarks", []):
        name = b.get("name")
        sm = b.get("sampledMetrics", {})
        m = b.get("metrics", {})
        def p(metric, key):
            v = sm.get(metric, {}).get(key)
            return f"{v:.1f}" if isinstance(v, (int, float)) else "-"
        fc = m.get("frameCount", {})
        rows.append((name, p("frameOverrunMs", "P50"), p("frameOverrunMs", "P90"), p("frameOverrunMs", "P95"),
                     p("frameOverrunMs", "P99"), p("frameDurationCpuMs", "P50"), p("frameDurationCpuMs", "P90"),
                     p("frameDurationCpuMs", "P99"),
                     f"{fc.get('median', '-')}" + (f" ({fc.get('minimum')}–{fc.get('maximum')})" if fc else "")))
print("### Macrobenchmark (FrameTimeline) — emulator, compare runs not absolute values\n")
print("frameOverrunMs < 0 = frame finished before its deadline; > 0 = missed by that many ms.\n")
print("| Test | overrun P50 | P90 | P95 | P99 | CPU P50 | CPU P90 | CPU P99 | frames/iter median (min–max) |")
print("|---|---|---|---|---|---|---|---|---|")
for r in sorted(rows):
    print("| " + " | ".join(str(x) for x in r) + " |")

for path in glob.glob(f"{out}/**/engine-metrics.csv", recursive=True):
    print("\n### Engine CPU / memory\n")
    for line in open(path):
        print("- " + line.strip())
