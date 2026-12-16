#!/usr/bin/env bash
# Runs inside the emulator. Lifecycle tests and benchmarks use the release-equivalent
# "benchmark" build; profile generation uses the non-minified release build.
set -u
SUITE="${1:-all}"
FAIL=0
P=com.supershade.benchmark
run() {
  ./gradlew --no-daemon "$1" "-Pandroid.testInstrumentationRunnerArguments.class=$2" || FAIL=1
  # Record free space on the runner and in the emulator after each suite.
  df -h . | tail -1
  adb shell df -h /data | tail -1 || true
}

adb shell settings put global window_animation_scale 1
adb shell settings put global animator_duration_scale 1

if [ "$SUITE" = settingsshots ]; then
  run :benchmark:connectedBenchmarkAndroidTest $P.SettingsScreenshotsTest
fi
if [ "$SUITE" = blurprobe ]; then
  run :benchmark:connectedBenchmarkAndroidTest $P.ShadeBlurProbeTest
fi
if [ "$SUITE" = all ] || [ "$SUITE" = lifecycle ]; then
  run :benchmark:connectedBenchmarkAndroidTest $P.ShadeLifecycleTest
fi
if [ "$SUITE" = all ] || [ "$SUITE" = benchmarks ]; then
  # One benchmark at a time, clearing its traces off the emulator afterwards: run together,
  # the perfetto traces filled the emulator's storage and took it offline mid-suite. Results
  # of each run are kept in a separate folder so a later run can't overwrite them.
  OUT=benchmark/build/outputs/connected_android_test_additional_output
  mkdir -p benchmark/build/per-test
  for T in dragBalancedWarm dragQualityWarm dragPerformanceWarm dragBalancedCold \
           dragBalancedBlurOff dragBalancedBlurFull broadcastOpenBackBalancedWarm; do
    echo "=== $T ==="
    adb wait-for-device || true
    run :benchmark:connectedBenchmarkAndroidTest "$P.ShadeMotionBenchmark#$T"
    mkdir -p "benchmark/build/per-test/$T"
    cp -r "$OUT" "benchmark/build/per-test/$T/" 2>/dev/null || true
    cp -r benchmark/build/outputs/androidTest-results "benchmark/build/per-test/$T/" 2>/dev/null || true
    adb shell 'rm -rf /sdcard/Android/media/com.supershade.benchmark/* /data/local/tmp/*.perfetto-trace /data/misc/perfetto-traces/*' || true
  done
  # Put every run's output back where the summary step looks for it.
  mkdir -p "$OUT"
  for d in benchmark/build/per-test/*/; do cp -r "$d"connected_android_test_additional_output/. "$OUT/" 2>/dev/null || true; done
fi
if [ "$SUITE" = all ] || [ "$SUITE" = profile ]; then
  adb root || true
  sleep 3
  run :benchmark:connectedNonMinifiedReleaseAndroidTest $P.BaselineProfileGenerator
fi
adb logcat -d -b crash > benchmark/build/crash.txt || true
mkdir -p benchmark/build/outputs/connected_android_test_additional_output
cp benchmark/build/crash.txt benchmark/build/outputs/connected_android_test_additional_output/ || true
exit $FAIL
