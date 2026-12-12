#!/usr/bin/env bash
# Emulator smoke test + motion benchmark for Luma Shade.
# Usage: benchmark.sh <apk> <out-dir> <label>
#
# Measures, per open/close cycle:
#   * trigger -> first rendered frame (ms), from the receiver's log line to the
#     first FrameCompleted timestamp in `dumpsys gfxinfo framestats`
#   * frame durations / janky frames for opening, closing and drag gestures
# plus memory (PSS), idle CPU and crash-buffer contents.
#
# Numbers come from a software-rendered emulator: compare runs with each other,
# not with a physical 120 Hz phone.
set -uo pipefail

APK="$1"; OUT="$2"; LABEL="${3:-run}"
PKG=com.lumashade.personal
RECEIVER="$PKG/com.supershade.service.ShadeOpenReceiver"
TILE="$PKG/com.supershade.service.SuperShadeTileService"
mkdir -p "$OUT/frames" "$OUT/shots"

log() { echo "[bench] $*"; }
sh() { adb shell "$@"; }

log "device: $(sh getprop ro.build.version.release) / $(sh wm size) / $(sh wm density)"
adb install -r -g "$APK" || { log "install failed"; exit 1; }
sh appops set $PKG SYSTEM_ALERT_WINDOW allow
sh cmd notification allow_listener $PKG/com.supershade.service.NotificationCollector || true
sh pm grant $PKG android.permission.POST_NOTIFICATIONS || true
sh settings put global window_animation_scale 1
sh settings put global transition_animation_scale 1
sh settings put global animator_duration_scale 1

# Activate Luma Shade the same way a user can: via its Quick Settings tile.
sh am start -W -n $PKG/com.supershade.MainActivity >/dev/null
sleep 4
sh input keyevent KEYCODE_HOME
sh cmd statusbar add-tile $TILE || true
sleep 2
# The tile toggles "active"; retry until the service stays up (tile clicks can be dropped).
for attempt in 1 2 3 4; do
  sh cmd statusbar click-tile $TILE || true
  sleep 5
  sh cmd statusbar collapse || true
  if sh dumpsys activity services $PKG | grep -q ShadeService; then break; fi
  log "activation attempt $attempt did not start ShadeService"
done

for i in $(seq 1 6); do
  sh cmd notification post -S bigtext -t "Benchmark $i" "bench$i" \
    "Luma Shade benchmark notification number $i with enough text to wrap onto a second line." >/dev/null || true
done
sleep 2

if sh dumpsys activity services $PKG | grep -q ShadeService; then
  log "ShadeService running"
else
  log "WARNING: ShadeService not running"
fi

SB=$(sh dumpsys window | grep -oE 'type=statusBars frame=\[0,0\]\[[0-9]+,[0-9]+\]' | head -1 | grep -oE '[0-9]+\]$' | tr -d ']')
SB=${SB:-140}
read -r W H < <(sh wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | tr 'x' ' ')
CX=$((W / 2))
NAV=$(sh dumpsys window | grep -oE 'type=navigationBars frame=\[0,[0-9]+\]\[[0-9]+,[0-9]+\]' | head -1 | grep -oE '\[0,[0-9]+\]' | grep -oE '[0-9]+\]' | tr -d ']')
NAV=$(( ${NAV:-$((H - 96))} ))
NAV=$((H - NAV))
log "status bar ${SB}px, screen ${W}x${H}"

open_shade() { sh cmd activity broadcast -a com.lumashade.personal.action.OPEN_SHADE -n $RECEIVER >/dev/null; }

dump_frames() { sh dumpsys gfxinfo $PKG framestats > "$OUT/frames/$1.txt"; }
reset_frames() { sh dumpsys gfxinfo $PKG reset >/dev/null; }

# Warm-up: first open after process start is excluded from the measurements.
sh logcat -c
open_shade; sleep 1.5; sh input keyevent KEYCODE_BACK; sleep 1.5
adb exec-out screencap -p > "$OUT/shots/warmup-closed.png"

# 1) Programmatic open (broadcast) + Back to close.
#    The open dump is taken while the shade window still exists (the 1.0 build destroys
#    its window on close, which discards that window's per-frame records).
for i in $(seq 1 8); do
  reset_frames
  sh logcat -c
  open_shade
  sleep 3
  [ "$i" = 1 ] && adb exec-out screencap -p > "$OUT/shots/open.png"
  dump_frames "open-$i"
  sh logcat -d -v monotonic -s ShadeOpenReceiver:* > "$OUT/frames/open-$i.log"
  sh input keyevent KEYCODE_BACK
  sleep 2.5
  dump_frames "close-$i"
done

sh logcat -G 8M || true
sh logcat -c
# 2) Finger drag from just below the status bar, then swipe up inside the panel
for i in $(seq 1 6); do
  reset_frames
  sh input swipe $CX $((SB + 24)) $CX $((H * 6 / 10)) 260
  sleep 3
  adb exec-out screencap -p > "$OUT/shots/drag-open-$i.png"
  sh dumpsys window windows | grep -E "Window\{.*LumaShade|mViewVisibility|isVisible" | grep -A2 LumaShade > "$OUT/frames/windows-drag-$i.txt" || true
  dump_frames "dragopen-$i"
  # Start on the bottom handle row (just above the navigation bar): the panel's own
  # close affordance. Swipes that start on the list scroll it first, by design.
  sh input swipe $CX $((H - NAV - 40)) $CX $((H * 25 / 100)) 160
  sleep 2.5
  [ "$i" = 1 ] && adb exec-out screencap -p > "$OUT/shots/drag-closed.png"
  dump_frames "dragclose-$i"
done

sh logcat -d -v monotonic -s LumaMotion:* > "$OUT/motion-drag.log"
# 3) Rapid repeated open/close
reset_frames
for i in $(seq 1 6); do
  open_shade; sleep 0.25; sh input keyevent KEYCODE_BACK; sleep 0.25
done
sleep 2
dump_frames "rapid"
adb exec-out screencap -p > "$OUT/shots/after-rapid.png"

# 4) Home while open
open_shade; sleep 3; sh input keyevent KEYCODE_HOME; sleep 2.5
adb exec-out screencap -p > "$OUT/shots/after-home.png"
sh dumpsys window | grep -E "mCurrentFocus" > "$OUT/focus-after-home.txt" || true

# Resource usage
PID=$(sh pidof $PKG | tr -d '\r')
sh dumpsys meminfo $PKG > "$OUT/meminfo.txt"
if [ -n "$PID" ]; then
  T1=$(sh cat /proc/$PID/stat | awk '{print $14+$15}')
  sleep 30
  T2=$(sh cat /proc/$PID/stat | awk '{print $14+$15}')
  echo "$((T2 - T1))" > "$OUT/idle-cpu-ticks-30s.txt"
fi
sh dumpsys gfxinfo $PKG > "$OUT/gfxinfo-summary.txt"
sh logcat -d -b crash > "$OUT/crash.txt"
sh logcat -d -v monotonic > "$OUT/logcat.txt"
python3 "$(dirname "$0")/summarize.py" "$OUT" "$LABEL" | tee "$OUT/summary.md"
