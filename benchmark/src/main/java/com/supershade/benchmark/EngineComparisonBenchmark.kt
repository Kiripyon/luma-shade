package com.supershade.benchmark

import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A/B/C engine comparison with identical content and gestures (Balanced preset, warm).
 * FrameTimeline frame metrics come from Macrobenchmark; CPU ticks during the gestures,
 * idle CPU while hidden and PSS are appended to engine-metrics.csv.
 */
@OptIn(ExperimentalMetricApi::class)
@RunWith(AndroidJUnit4::class)
class EngineComparisonBenchmark {

    @get:Rule
    val rule = MacrobenchmarkRule()

    private fun run(engine: String) {
        var cpuActive = 0L
        var iterations = 0
        rule.measureRepeated(
            packageName = ShadeDevice.PKG,
            metrics = listOf(FrameTimingMetric()),
            iterations = 8,
            setupBlock = {
                ShadeDevice.prepare()
                ShadeDevice.setMotion("balanced", preload = true, engine = engine)
                ShadeDevice.postNotifications(8)
                ShadeDevice.swipeOpen(); Thread.sleep(1000); device.pressBack(); Thread.sleep(1000)
            },
        ) {
            val before = ShadeDevice.cpuTicks()
            repeat(3) {
                ShadeDevice.swipeOpen(); Thread.sleep(900)
                // scroll the list, then close from the handle
                val x = device.displayWidth / 2
                device.swipe(x, device.displayHeight * 75 / 100, x, device.displayHeight * 55 / 100, 15)
                Thread.sleep(500)
                ShadeDevice.swipeClose(); Thread.sleep(900)
            }
            val after = ShadeDevice.cpuTicks()
            if (before >= 0 && after >= before) { cpuActive += after - before; iterations++ }
        }
        // Idle: shade hidden, nothing touching the screen.
        Thread.sleep(2000)
        val i0 = ShadeDevice.cpuTicks(); Thread.sleep(20_000); val i1 = ShadeDevice.cpuTicks()
        ShadeDevice.record(
            "$engine,cpu_ticks_per_iteration=${if (iterations > 0) cpuActive / iterations else -1}," +
                "idle_cpu_ticks_20s=${i1 - i0},pss_kb=${ShadeDevice.pssKb()}"
        )
        ShadeDevice.setMotion("balanced", engine = "full")
    }

    @Test fun engineA_compose() = run("compose")
    @Test fun engineB_views() = run("views")
    @Test fun engineC_surface() = run("surface")
    @Test fun engineFull_compose() = run("full")
}
