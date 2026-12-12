#!/usr/bin/env python3
"""Summarise benchmark.sh output into markdown + summary.json.

Frame-time distributions come from the per-process histogram in `dumpsys gfxinfo`
(cumulative since the last reset), so they include windows that were destroyed before
the dump. Close = (dump after close) - (dump while open). Trigger latency uses the
per-frame records of the dump taken while the shade window is alive.
"""
import json
import os
import re
import statistics
import sys
from collections import Counter

out, label = sys.argv[1], sys.argv[2]
F = lambda name: os.path.join(out, "frames", name)


def histogram(path):
    if not os.path.exists(path):
        return Counter()
    for line in open(path, errors="replace"):
        if line.startswith("HISTOGRAM:"):
            return Counter({int(k[:-2]): int(v) for k, v in re.findall(r"(\d+ms)=(\d+)", line)})
    return Counter()


def framestats(path):
    rows, header = [], None
    if not os.path.exists(path):
        return rows
    for line in open(path, errors="replace"):
        line = line.strip()
        if line.startswith("Flags,"):
            header = line.rstrip(",").split(",")
        elif header and re.match(r"^\d+,", line):
            d = dict(zip(header, line.rstrip(",").split(",")))
            try:
                if int(d["Flags"]) == 0:
                    rows.append((int(d["IntendedVsync"]), int(d["FrameCompleted"])))
            except (KeyError, ValueError):
                pass
    return sorted(set(r for r in rows if r[1] > r[0]))


def stats(h):
    n = sum(h.values())
    if n <= 0:
        return {"frames": 0}
    def pct(p):
        target, acc = n * p, 0
        for b in sorted(h):
            acc += h[b]
            if acc >= target:
                return b
        return max(h)
    return {
        "frames": n,
        "over_16ms_pct": round(100 * sum(c for b, c in h.items() if b > 16) / n, 1),
        "over_33ms_pct": round(100 * sum(c for b, c in h.items() if b > 33) / n, 1),
        "p50_ms": pct(0.5), "p90_ms": pct(0.9), "p99_ms": pct(0.99),
    }


def pos(c):
    return Counter({k: v for k, v in c.items() if v > 0})


groups = {"open (broadcast)": Counter(), "close (Back)": Counter(),
          "drag open": Counter(), "swipe-up close": Counter(), "rapid open/close": Counter()}
for i in range(1, 21):
    o, c = histogram(F(f"open-{i}.txt")), histogram(F(f"close-{i}.txt"))
    groups["open (broadcast)"] += o
    groups["close (Back)"] += pos(c - o)
    do, dc = histogram(F(f"dragopen-{i}.txt")), histogram(F(f"dragclose-{i}.txt"))
    groups["drag open"] += do
    groups["swipe-up close"] += pos(dc - do)
groups["rapid open/close"] += histogram(F("rapid.txt"))

result = {"label": label, "scenarios": {k: stats(v) for k, v in groups.items()}}

lat_first, lat_settle = [], []
for i in range(1, 21):
    logp = F(f"open-{i}.log")
    if not os.path.exists(logp):
        continue
    t0 = None
    for line in open(logp, errors="replace"):
        m = re.match(r"^\s*(\d+\.\d+)\s", line)
        if m and "ShadeOpenReceiver" in line:
            t0 = int(float(m.group(1)) * 1e9)
            break
    after = [f for f in framestats(F(f"open-{i}.txt")) if t0 and f[1] > t0]
    if not after:
        continue
    lat_first.append((after[0][1] - t0) / 1e6)
    last = after[0][1]
    for s, d in after[1:]:
        if s - last > 100e6:
            break
        last = d
    lat_settle.append((last - t0) / 1e6)

med = lambda xs: round(statistics.median(xs), 1) if xs else None
result["trigger_to_first_frame_ms_median"] = med(lat_first)
result["trigger_to_settled_ms_median"] = med(lat_settle)
result["latency_samples"] = len(lat_first)

def read(name):
    p = os.path.join(out, name)
    return open(p, errors="replace").read() if os.path.exists(p) else ""

m = re.search(r"TOTAL PSS:\s+(\d+)", read("meminfo.txt")) or re.search(r"TOTAL\s+(\d+)", read("meminfo.txt"))
result["pss_mb"] = round(int(m.group(1)) / 1024, 1) if m else None
try:
    result["idle_cpu_ticks_30s"] = int(read("idle-cpu-ticks-30s.txt").strip())
except ValueError:
    result["idle_cpu_ticks_30s"] = None
result["crashes"] = read("crash.txt").count("FATAL EXCEPTION")

json.dump(result, open(os.path.join(out, "summary.json"), "w"), indent=2)
print(f"### Benchmark: {label}\n")
print("| Scenario | Frames | >16 ms % | >33 ms % | p50 ms | p90 ms | p99 ms |")
print("|---|---|---|---|---|---|---|")
for k, s in result["scenarios"].items():
    print(f"| {k} | {s['frames']} | {s.get('over_16ms_pct','-')} | {s.get('over_33ms_pct','-')} | "
          f"{s.get('p50_ms','-')} | {s.get('p90_ms','-')} | {s.get('p99_ms','-')} |")
print()
print(f"- Trigger → first frame (median of {result['latency_samples']}): {result['trigger_to_first_frame_ms_median']} ms")
print(f"- Trigger → opening settled (median): {result['trigger_to_settled_ms_median']} ms")
print(f"- PSS after test: {result['pss_mb']} MB · idle CPU ticks/30 s: {result['idle_cpu_ticks_30s']} · crashes: {result['crashes']}")
