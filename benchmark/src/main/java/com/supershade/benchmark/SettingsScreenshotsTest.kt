package com.supershade.benchmark

import android.graphics.Bitmap
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import com.supershade.benchmark.ShadeDevice.device
import com.supershade.benchmark.ShadeDevice.sh
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Design review aid, not a pass/fail check: opens Luma's settings home and every settings page on
 * the emulator and saves screenshots (scrolling through long pages) to the test output folder, so
 * redesign work can be compared before and after. Uses the emulator's own test notifications only.
 */
@RunWith(AndroidJUnit4::class)
class SettingsScreenshotsTest {

    private val outDir: File by lazy {
        val args = InstrumentationRegistry.getArguments()
        val base = args.getString("additionalTestOutputDir")
            ?: InstrumentationRegistry.getInstrumentation().targetContext.externalMediaDirs.first().absolutePath
        File(base, "settings-shots").apply { mkdirs() }
    }

    private fun shot(name: String) {
        device.waitForIdle()
        Thread.sleep(700)
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(outDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Log.i("LumaShots", "saved $name")
    }

    /** Screenshots down a scrolling page until it stops moving (max [max] shots). */
    private fun shotPage(prefix: String, max: Int = 6) {
        var last: String? = null
        for (i in 0 until max) {
            shot("${prefix}_$i")
            val before = runCatching {
                device.findObjects(By.textStartsWith("")).take(6).joinToString { runCatching { it.text }.getOrNull() ?: "" }
            }.getOrDefault("$i")
            if (before == last) break
            last = before
            val w = device.displayWidth; val h = device.displayHeight
            device.swipe(w / 2, h * 3 / 4, w / 2, h / 4, 40)
        }
    }

    @Test
    fun captureSettingsPages() {
        ShadeDevice.prepare()
        sh("am start -W -n ${ShadeDevice.PKG}/com.supershade.MainActivity")
        device.wait(Until.hasObject(By.pkg(ShadeDevice.PKG)), 5000)
        Thread.sleep(1500)
        device.findObject(By.text("Skip for now"))?.click()
        Thread.sleep(800)
        shotPage("00_home", max = 3)

        val pages = listOf(
            "01_system" to "Permissions",
            "02_appearance" to "Look & feel",
            "03_tiles" to "Quick tiles",
            "04_notifications" to "Notifications",
            "05_live" to "Now bar",
            "06_gestures" to "Gestures",
            "07_motion" to "Motion",
            "08_about" to "About",
        )
        for ((prefix, title) in pages) {
            // Scroll home back to the top, then find the category card (scroll down if needed).
            repeat(3) { device.swipe(device.displayWidth / 2, device.displayHeight / 3, device.displayWidth / 2, device.displayHeight * 5 / 6, 15) }
            Thread.sleep(500)
            var opened = false
            for (attempt in 0 until 5) {
                val card = device.findObject(By.text(title))
                if (card == null) {
                    device.swipe(device.displayWidth / 2, device.displayHeight * 2 / 3, device.displayWidth / 2, device.displayHeight / 3, 30)
                    Thread.sleep(600)
                    continue
                }
                runCatching { card.click() }
                // A settings page has a Back button in its header.
                if (device.wait(Until.hasObject(By.desc("Back")), 2500) == true) { opened = true; break }
            }
            if (!opened) { Log.w("LumaShots", "couldn't open $title"); continue }
            Thread.sleep(600)
            shotPage(prefix)
            runCatching { device.findObject(By.desc("Back"))?.click() } .getOrNull() ?: device.pressBack()
            device.wait(Until.gone(By.desc("Back")), 2500)
            Thread.sleep(600)
        }

        // App rules, opened the way the shade's "Luma rules for this app" does (with one app open).
        sh("am start -W -n ${ShadeDevice.PKG}/com.supershade.MainActivity -f 0x24000000 " +
            "--es luma_open_page apps --es luma_open_app com.android.settings")
        if (device.wait(Until.hasObject(By.text("App rules")), 4000) == true) {
            device.wait(Until.hasObject(By.text("Alerts")), 6000)
            shotPage("09_apps", max = 2)
        } else {
            Log.w("LumaShots", "couldn't open App rules")
        }
    }
}
