package com.supershade.benchmark

import android.graphics.Bitmap
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supershade.benchmark.ShadeDevice.device
import com.supershade.benchmark.ShadeDevice.isWindowVisible
import com.supershade.benchmark.ShadeDevice.sh
import com.supershade.benchmark.ShadeDevice.swipeOpen
import com.supershade.benchmark.ShadeDevice.waitFor
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Investigation probe (not a pass/fail check): on a real phone the backdrop blur only shows
 * after the open panel is nudged. This opens the shade over Luma's own settings (lots of
 * sharp text behind), then logs, before and after a small nudge:
 *  - how sharp the area behind the empty part of the panel is (blurred = low),
 *  - the shade window's attributes from `dumpsys window`,
 *  - SurfaceFlinger's blur-related layer lines.
 */
@RunWith(AndroidJUnit4::class)
class ShadeBlurProbeTest {

    private fun log(msg: String) = msg.lines().forEach { Log.i("LumaBlurProbe", it) }

    @Before
    fun setUp() {
        ShadeDevice.prepare()
        ShadeDevice.setMotion("balanced", preload = true, blur = 1.0f)
    }

    private fun sharpness(tag: String): Double {
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            ?: return -1.0
        val w = bmp.width; val h = bmp.height
        val y0 = (h * 0.62).toInt(); val y1 = (h * 0.85).toInt()
        var sum = 0.0; var n = 0
        var y = y0
        while (y < y1) {
            var x = 4
            while (x < w - 4) {
                val a = bmp.getPixel(x, y); val b = bmp.getPixel(x + 2, y)
                sum += abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)).toDouble()
                n++; x += 3
            }
            y += 3
        }
        val v = if (n == 0) -1.0 else sum / n
        log("sharpness[$tag]=${"%.2f".format(v)}")
        return v
    }

    private fun dumpState(tag: String) {
        val win = sh("dumpsys window windows")
        val i = win.indexOf(" LumaShade}")
        if (i >= 0) {
            win.substring(i, minOf(win.length, i + 3000)).lines()
                .filter { it.contains("mAttrs") || it.contains("bbr") || it.contains("fl=") || it.contains("isVisible") || it.contains("mViewVisibility") || it.contains("mHasSurface") }
                .take(12).forEach { log("win[$tag] ${it.trim()}") }
        } else log("win[$tag] LumaShade window not found")
        sh("dumpsys window").lines().filter { it.contains("blur", ignoreCase = true) }.take(10)
            .forEach { log("wm[$tag] ${it.trim()}") }
        sh("dumpsys SurfaceFlinger").lines()
            .filter { it.contains("blur", ignoreCase = true) || it.contains("Dim Layer", ignoreCase = true) || it.contains("LumaShade") }
            .take(40).forEach { log("sf[$tag] ${it.trim()}") }
    }

    private fun probe(backdrop: String, open: () -> Unit) {
        log("==== backdrop=$backdrop ====")
        sh("am broadcast -a com.lumashade.personal.debug.SET_MOTION -p ${ShadeDevice.PKG} --es preset balanced --es backdrop $backdrop")
        Thread.sleep(800)
        sh("am start -W -n ${ShadeDevice.PKG}/com.supershade.MainActivity")
        Thread.sleep(1500)
        sharpness("$backdrop:closed")
        sh("am broadcast -a com.lumashade.personal.debug.DIAG_START -p ${ShadeDevice.PKG}")
        open()
        waitFor(3000) { isWindowVisible("LumaShade") }
        Thread.sleep(1500)
        sharpness("$backdrop:open_untouched")
        dumpState("$backdrop:open_untouched")
        Thread.sleep(2500)
        sharpness("$backdrop:open_untouched_4s")
        // Nudge: drag the empty part of the panel up a little, slowly, and let go.
        val x = device.displayWidth / 2
        val yy = device.displayHeight * 7 / 10
        device.swipe(x, yy, x, yy - 60, 30)
        Thread.sleep(1500)
        sharpness("$backdrop:after_nudge")
        dumpState("$backdrop:after_nudge")
        sh("am broadcast -a com.lumashade.personal.debug.DIAG_STOP -p ${ShadeDevice.PKG}")
        Thread.sleep(800)
        device.pressBack(); waitFor(3000) { !isWindowVisible("LumaShade") }
        device.pressHome()
        Thread.sleep(800)
    }

    @Test
    fun blurBeforeAndAfterNudge() {
        log("crossWindowBlur=" + sh("getprop ro.surface_flinger.supports_background_blur").trim() +
            " disable_blurs=" + sh("getprop persist.sysui.disableBlur").trim())
        probe("frosted") { swipeOpen() }
        probe("blurry") { swipeOpen() }
        probe("frosted") { ShadeDevice.broadcastOpen() }
        probe("opaque") { swipeOpen() }
    }
}
