

emulator-5554primaryµ<
{
ShadeMotionBenchmarkcom.supershade.benchmarkdragBalancedBlurOff2­ü«ÙÀƒª¸:Êü«ÙÀžÁB
emulator-5554primaryÓ
–java.lang.IllegalStateException: Observed no renderthread slices in trace - verify that your benchmark is redrawing and is hardware accelerated (which is the default).
at androidx.benchmark.macro.perfetto.FrameTimingQuery.getFrameData$benchmark_macro_release(FrameTimingQuery.kt:186)
at androidx.benchmark.macro.FrameTimingMetric.getMeasurements$benchmark_macro_release(Metric.kt:160)
at androidx.benchmark.macro.MacrobenchmarkPhaseKt$runPhase$2$4.invoke(MacrobenchmarkPhase.kt:169)
at androidx.benchmark.macro.MacrobenchmarkPhaseKt$runPhase$2$4.invoke(MacrobenchmarkPhase.kt:163)
at androidx.benchmark.perfetto.PerfettoTraceProcessor.loadTrace(PerfettoTraceProcessor.kt:152)
at androidx.benchmark.macro.MacrobenchmarkPhaseKt.runPhase(MacrobenchmarkPhase.kt:163)
at androidx.benchmark.macro.MacrobenchmarkKt$macrobenchmark$4.invoke(Macrobenchmark.kt:267)
at androidx.benchmark.macro.MacrobenchmarkKt$macrobenchmark$4.invoke(Macrobenchmark.kt:264)
at androidx.benchmark.perfetto.PerfettoTraceProcessor$Companion.runServer-VtjQ1oo(PerfettoTraceProcessor.kt:133)
at androidx.benchmark.perfetto.PerfettoTraceProcessor$Companion.runServer(PerfettoTraceProcessor.kt:108)
at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmark(Macrobenchmark.kt:264)
at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmarkWithStartupMode(Macrobenchmark.kt:401)
at androidx.benchmark.macro.junit4.MacrobenchmarkRule.measureRepeated(MacrobenchmarkRule.kt:108)
at androidx.benchmark.macro.junit4.MacrobenchmarkRule.measureRepeated$default(MacrobenchmarkRule.kt:99)
at com.supershade.benchmark.ShadeMotionBenchmark.run(ShadeMotionBenchmark.kt:28)
at com.supershade.benchmark.ShadeMotionBenchmark.run$default(ShadeMotionBenchmark.kt:27)
at com.supershade.benchmark.ShadeMotionBenchmark.dragBalancedBlurOff(ShadeMotionBenchmark.kt:55)
java.lang.IllegalStateException–java.lang.IllegalStateException: Observed no renderthread slices in trace - verify that your benchmark is redrawing and is hardware accelerated (which is the default).
at androidx.benchmark.macro.perfetto.FrameTimingQuery.getFrameData$benchmark_macro_release(FrameTimingQuery.kt:186)
at androidx.benchmark.macro.FrameTimingMetric.getMeasurements$benchmark_macro_release(Metric.kt:160)
at androidx.benchmark.macro.MacrobenchmarkPhaseKt$runPhase$2$4.invoke(MacrobenchmarkPhase.kt:169)
at androidx.benchmark.macro.MacrobenchmarkPhaseKt$runPhase$2$4.invoke(MacrobenchmarkPhase.kt:163)
at androidx.benchmark.perfetto.PerfettoTraceProcessor.loadTrace(PerfettoTraceProcessor.kt:152)
at androidx.benchmark.macro.MacrobenchmarkPhaseKt.runPhase(MacrobenchmarkPhase.kt:163)
at androidx.benchmark.macro.MacrobenchmarkKt$macrobenchmark$4.invoke(Macrobenchmark.kt:267)
at androidx.benchmark.macro.MacrobenchmarkKt$macrobenchmark$4.invoke(Macrobenchmark.kt:264)
at androidx.benchmark.perfetto.PerfettoTraceProcessor$Companion.runServer-VtjQ1oo(PerfettoTraceProcessor.kt:133)
at androidx.benchmark.perfetto.PerfettoTraceProcessor$Companion.runServer(PerfettoTraceProcessor.kt:108)
at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmark(Macrobenchmark.kt:264)
at androidx.benchmark.macro.MacrobenchmarkKt.macrobenchmarkWithStartupMode(Macrobenchmark.kt:401)
at androidx.benchmark.macro.junit4.MacrobenchmarkRule.measureRepeated(MacrobenchmarkRule.kt:108)
at androidx.benchmark.macro.junit4.MacrobenchmarkRule.measureRepeated$default(MacrobenchmarkRule.kt:99)
at com.supershade.benchmark.ShadeMotionBenchmark.run(ShadeMotionBenchmark.kt:28)
at com.supershade.benchmark.ShadeMotionBenchmark.run$default(ShadeMotionBenchmark.kt:27)
at com.supershade.benchmark.ShadeMotionBenchmark.dragBalancedBlurOff(ShadeMotionBenchmark.kt:55)
"µ
1
&additionaltestoutput.benchmark.messageandroidÿ
ü/home/runner/work/luma-shade/luma-shade/benchmark/build/outputs/connected_android_test_additional_output/benchmark/connected/emulator-5554 - 15/additionaltestoutput.benchmark.message_com.supershade.benchmark.ShadeMotionBenchmark.dragBalancedBlurOff.txt"š
/
$additionaltestoutput.benchmark.traceandroidæ
ã/home/runner/work/luma-shade/luma-shade/benchmark/build/outputs/connected_android_test_additional_output/benchmark/connected/emulator-5554 - 15/ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace"à

logcatandroidÊ
Ç/home/runner/work/luma-shade/luma-shade/benchmark/build/outputs/androidTest-results/connected/benchmark/emulator-5554 - 15/logcat-com.supershade.benchmark.ShadeMotionBenchmark-dragBalancedBlurOff.txt"§

device-infoandroidŒ
‰/home/runner/work/luma-shade/luma-shade/benchmark/build/outputs/androidTest-results/connected/benchmark/emulator-5554 - 15/device-info.pb"¨

device-info.meminfoandroid…
‚/home/runner/work/luma-shade/luma-shade/benchmark/build/outputs/androidTest-results/connected/benchmark/emulator-5554 - 15/meminfo"¨

device-info.cpuinfoandroid…
‚/home/runner/work/luma-shade/luma-shade/benchmark/build/outputs/androidTest-results/connected/benchmark/emulator-5554 - 15/cpuinfo*Š
ladditionalTestOutputFile_ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace™/sdcard/Android/media/com.supershade.benchmark/additional_test_output/ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace*"
 android.studio.display.benchmark*Û
"android.studio.v2display.benchmark´    [Trace with processing error: Observed no renderthread slices in trace - verify...](file://ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace)
*y
0android.studio.v2display.benchmark.outputDirPathE/sdcard/Android/media/com.supershade.benchmark/additional_test_output*Š
ladditionalTestOutputFile_ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace™/sdcard/Android/media/com.supershade.benchmark/additional_test_output/ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace*"
 android.studio.display.benchmark*Û
"android.studio.v2display.benchmark´    [Trace with processing error: Observed no renderthread slices in trace - verify...](file://ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace)
*y
0android.studio.v2display.benchmark.outputDirPathE/sdcard/Android/media/com.supershade.benchmark/additional_test_output*Š
ladditionalTestOutputFile_ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace™/sdcard/Android/media/com.supershade.benchmark/additional_test_output/ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace*"
 android.studio.display.benchmark*Û
"android.studio.v2display.benchmark´    [Trace with processing error: Observed no renderthread slices in trace - verify...](file://ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace)
*y
0android.studio.v2display.benchmark.outputDirPathE/sdcard/Android/media/com.supershade.benchmark/additional_test_output*Š
ladditionalTestOutputFile_ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace™/sdcard/Android/media/com.supershade.benchmark/additional_test_output/ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace*"
 android.studio.display.benchmark*Û
"android.studio.v2display.benchmark´    [Trace with processing error: Observed no renderthread slices in trace - verify...](file://ShadeMotionBenchmark_dragBalancedBlurOff_iter000_2026-12-22-22-48-39.perfetto-trace)
*y
0android.studio.v2display.benchmark.outputDirPathE/sdcard/Android/media/com.supershade.benchmark/additional_test_output*Œ
c
test-results.logOcom.google.testing.platform.runtime.android.driver.AndroidInstrumentationDriver–
“/home/runner/work/luma-shade/luma-shade/benchmark/build/outputs/androidTest-results/connected/benchmark/emulator-5554 - 15/testlog/test-results.log 2
text/plain