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

if [ "$SUITE" = all ] || [ "$SUITE" = lifecycle ]; then
  run :benchmark:connectedBenchmarkAndroidTest $P.ShadeLifecycleTest
fi
if [ "$SUITE" = all ] || [ "$SUITE" = benchmarks ]; then
  run :benchmark:connectedBenchmarkAndroidTest $P.ShadeMotionBenchmark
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
