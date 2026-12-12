package com.supershade.benchmark

import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Frame metrics for the shade's open/close motion, measured by Macrobenchmark from the
 * system's FrameTimeline data (frameOverrunMs = how late each frame was relative to its
 * deadline; frameDurationCpuMs = UI+RenderThread time). Each test performs identical
 * gestures; results report min/median/max over the iterations.
 *
 * "warm" = overlay preloaded (1.1+ default). "cold" = preloading off, so every open
 * creates the window and composition.
 */
@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class ShadeMotionBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    private fun run(preset: String, preload: Boolean = true, blur: Float? = null, programmatic: Boolean = false) =
        rule.measureRepeated(
            packageName = ShadeDevice.PKG,
            metrics = listOf(FrameTimingMetric()),
            iterations = 8,
            setupBlock = {
                ShadeDevice.prepare()
                ShadeDevice.setMotion(preset, preload, blur)
                ShadeDevice.postNotifications()
                // One open/close outside the measurement so "warm" really is warm.
                ShadeDevice.swipeOpen(); Thread.sleep(900); device.pressBack(); Thread.sleep(900)
            },
        ) {
            repeat(3) {
                if (programmatic) {
                    ShadeDevice.broadcastOpen(); Thread.sleep(900)
                    device.pressBack(); Thread.sleep(900)
                } else {
                    ShadeDevice.swipeOpen(); Thread.sleep(900)
                    ShadeDevice.swipeClose(); Thread.sleep(900)
                }
            }
        }

    @Test fun dragBalancedWarm() = run("balanced")
    @Test fun dragQualityWarm() = run("quality")
    @Test fun dragPerformanceWarm() = run("performance")
    @Test fun dragBalancedCold() = run("balanced", preload = false)
    @Test fun dragBalancedBlurOff() = run("balanced", blur = 0f)
    @Test fun dragBalancedBlurFull() = run("balanced", blur = 1f)
    @Test fun broadcastOpenBackBalancedWarm() = run("balanced", programmatic = true)
}
