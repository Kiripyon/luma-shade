package com.supershade.benchmark

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice

/**
 * Device helpers shared by the benchmarks and regression tests. All gestures use fixed
 * coordinates and step counts (UiAutomator injects one MOVE every ~5 ms per step), so every
 * run performs exactly the same distance, duration and velocity.
 */
object ShadeDevice {
    const val PKG = "com.lumashade.personal"
    private const val RECEIVER = "$PKG/com.supershade.service.ShadeOpenReceiver"

    val device: UiDevice by lazy { UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()) }

    fun sh(cmd: String): String = device.executeShellCommand(cmd)

    /** Grants what a user grants in setup and turns Luma Shade on (via the adb-only receiver). */
    fun prepare() {
        sh("appops set $PKG SYSTEM_ALERT_WINDOW allow")
        sh("cmd notification allow_listener $PKG/com.supershade.service.NotificationCollector")
        sh("pm grant $PKG android.permission.POST_NOTIFICATIONS")
        sh("wm dismiss-keyguard")
        sh("am broadcast -a com.lumashade.personal.debug.ACTIVATE -p $PKG")
        waitFor(8_000) { sh("dumpsys activity services $PKG").contains("ShadeService") }
        sh("cmd statusbar collapse")
        device.pressHome()
        device.waitForIdle()
    }

    fun setMotion(preset: String, preload: Boolean = true, blur: Float? = null) {
        val blurArg = if (blur != null) " --ef blur $blur" else ""
        sh("am broadcast -a com.lumashade.personal.debug.SET_MOTION -p $PKG --es preset $preset --ez preload $preload$blurArg")
        Thread.sleep(600)
    }

    fun postNotifications(count: Int = 6) {
        repeat(count) { i ->
            sh("cmd notification post -S bigtext -t Benchmark bench$i Benchmark_notification_$i")
        }
    }

    val statusBarHeight: Int by lazy {
        Regex("""type=statusBars frame=\[0,0\]\[\d+,(\d+)\]""").find(sh("dumpsys window"))
            ?.groupValues?.get(1)?.toInt() ?: 100
    }

    private val navBarTop: Int by lazy {
        Regex("""type=navigationBars frame=\[0,(\d+)\]""").find(sh("dumpsys window"))
            ?.groupValues?.get(1)?.toInt() ?: (device.displayHeight - 100)
    }

    /** Identical drag from just below the status bar to 60% of the screen (~200 ms). */
    fun swipeOpen() {
        val x = device.displayWidth / 2
        device.swipe(x, statusBarHeight + 24, x, device.displayHeight * 6 / 10, 40)
    }

    /** Identical upward swipe starting on the panel's bottom handle (~100 ms). */
    fun swipeClose() {
        val x = device.displayWidth / 2
        device.swipe(x, navBarTop - 40, x, device.displayHeight / 4, 20)
    }

    fun broadcastOpen() {
        sh("am broadcast -a com.lumashade.personal.action.OPEN_SHADE -n $RECEIVER")
    }

    /** Parsed visibility of one of Luma Shade's windows ("LumaShade", "LumaShadeStatusBarBlocker", …). */
    fun isWindowVisible(title: String): Boolean {
        val dump = sh("dumpsys window windows")
        val start = dump.indexOf(" $title}")
        if (start < 0) return false
        val block = dump.substring(start, minOf(dump.length, start + 4000))
        val next = block.indexOf("Window #", 10).let { if (it < 0) block.length else it }
        return block.substring(0, next).contains("isVisible=true")
    }

    fun focusedWindow(): String =
        sh("dumpsys window").lineSequence().firstOrNull { it.contains("mCurrentFocus") }?.trim() ?: ""

    fun waitFor(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (condition()) return true
            Thread.sleep(100)
        }
        return condition()
    }
}
