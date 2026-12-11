#!/usr/bin/env python3
"""Summarise benchmark.sh output into a markdown table (and summary.json)."""
import glob
import json
import os
import re
import statistics
import sys

out, label = sys.argv[1], sys.argv[2]
JANK_NS = 16_666_667  # emulator renders at 60 Hz


def frames(path):
    rows, header = [], None
    with open(path, errors="replace") as f:
        for line in f:
            line = line.strip()
            if line.startswith("Flags,"):
                header = line.rstrip(",").split(",")
                continue
            if line.startswith("---"):
                if line.startswith("---PROFILEDATA---") and rows and header:
                    pass
                continue
            if header and re.match(r"^\d+,", line):
                vals = line.rstrip(",").split(",")
                if len(vals) < len(header):
                    continue
                d = dict(zip(header, vals))
                try:
                    if int(d["Flags"]) != 0:
                        continue
                    start, done = int(d["IntendedVsync"]), int(d["FrameCompleted"])
                except (KeyError, ValueError):
                    continue
                if done > start:
                    rows.append((start, done))
    return sorted(set(rows))


def stats(durs):
    if not durs:
        return {"frames": 0}
    durs = sorted(durs)
    pct = lambda p: durs[min(len(durs) - 1, int(len(durs) * p))] / 1e6
    return {
        "frames": len(durs),
        "janky_pct": round(100 * sum(d > JANK_NS for d in durs) / len(durs), 1),
        "p50_ms": round(pct(0.50), 1),
        "p90_ms": round(pct(0.90), 1),
        "p99_ms": round(pct(0.99), 1),
    }


result = {"label": label}
for group in ("open-back", "drag", "rapid"):
    durs = []
    for p in glob.glob(f"{out}/frames/{group}*.txt"):
        durs += [d - s for s, d in frames(p)]
    result[group] = stats(durs)

# Trigger -> first frame latency (receiver log line vs first FrameCompleted)
lat_first, lat_settle = [], []
for i in range(1, 21):
    logp, fp = f"{out}/frames/open-{i}.log", f"{out}/frames/open-back-{i}.txt"
    if not (os.path.exists(logp) and os.path.exists(fp)):
        continue
    t0 = None
    for line in open(logp, errors="replace"):
        m = re.match(r"^\s*(\d+\.\d+)\s", line)
        if m and "ShadeOpenReceiver" in line:
            t0 = int(float(m.group(1)) * 1e9)
            break
    fr = frames(fp)
    if t0 is None or not fr:
        continue
    after = [f for f in fr if f[1] > t0]
    if not after:
        continue
    lat_first.append((after[0][1] - t0) / 1e6)
    # "settled": last frame of the opening burst (frames closer than 100 ms apart)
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

try:
    m = re.search(r"TOTAL PSS:\s+(\d+)", open(f"{out}/meminfo.txt").read()) or \
        re.search(r"TOTAL\s+(\d+)", open(f"{out}/meminfo.txt").read())
    result["pss_mb"] = round(int(m.group(1)) / 1024, 1) if m else None
except OSError:
    result["pss_mb"] = None
try:
    result["idle_cpu_ticks_30s"] = int(open(f"{out}/idle-cpu-ticks-30s.txt").read().strip())
except (OSError, ValueError):
    result["idle_cpu_ticks_30s"] = None
crash = open(f"{out}/crash.txt", errors="replace").read() if os.path.exists(f"{out}/crash.txt") else ""
result["crashes"] = crash.count("FATAL EXCEPTION")

json.dump(result, open(f"{out}/summary.json", "w"), indent=2)
print(f"### Benchmark: {label}\n")
print("| Scenario | Frames | Janky % | p50 ms | p90 ms | p99 ms |")
print("|---|---|---|---|---|---|")
for g in ("open-back", "drag", "rapid"):
    s = result[g]
    print(f"| {g} | {s.get('frames')} | {s.get('janky_pct','-')} | {s.get('p50_ms','-')} | {s.get('p90_ms','-')} | {s.get('p99_ms','-')} |")
print()
print(f"- Trigger → first frame (median of {result['latency_samples']}): {result['trigger_to_first_frame_ms_median']} ms")
print(f"- Trigger → open animation settled (median): {result['trigger_to_settled_ms_median']} ms")
print(f"- PSS after test: {result['pss_mb']} MB · idle CPU ticks/30 s: {result['idle_cpu_ticks_30s']} · crashes: {result['crashes']}")
