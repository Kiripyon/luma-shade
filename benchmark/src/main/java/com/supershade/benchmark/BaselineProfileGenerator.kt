package com.supershade.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records which code runs while opening, dragging, scrolling and closing the shade, and
 * while opening settings. Run against the non-minified release build; the resulting
 * `*-baseline-prof.txt` (test additional output) replaces app/src/main/baseline-prof.txt.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = ShadeDevice.PKG, includeInStartupProfile = true) {
        ShadeDevice.prepare()
        ShadeDevice.postNotifications()
        repeat(3) {
            ShadeDevice.swipeOpen(); Thread.sleep(800)
            // scroll the notification list a little
            val x = device.displayWidth / 2
            device.swipe(x, device.displayHeight * 7 / 10, x, device.displayHeight * 5 / 10, 15)
            Thread.sleep(400)
            device.swipe(x, device.displayHeight * 5 / 10, x, device.displayHeight * 7 / 10, 15)
            Thread.sleep(400)
            ShadeDevice.swipeClose(); Thread.sleep(800)
            ShadeDevice.broadcastOpen(); Thread.sleep(800)
            device.pressBack(); Thread.sleep(800)
        }
        startActivityAndWait()
        device.pressBack()
    }
}
