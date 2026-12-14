package com.supershade.benchmark

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.supershade.benchmark.ShadeDevice.broadcastOpen
import com.supershade.benchmark.ShadeDevice.device
import com.supershade.benchmark.ShadeDevice.focusedWindow
import com.supershade.benchmark.ShadeDevice.isWindowVisible
import com.supershade.benchmark.ShadeDevice.sh
import com.supershade.benchmark.ShadeDevice.swipeClose
import com.supershade.benchmark.ShadeDevice.swipeOpen
import com.supershade.benchmark.ShadeDevice.waitFor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Gesture and lifecycle regression tests, run against the release-equivalent build.
 * They check window state through `dumpsys window`, so they verify what the system sees:
 * a hidden shade must not be visible, focused, or able to take touches.
 */
@RunWith(AndroidJUnit4::class)
class ShadeLifecycleTest {

    private val shade = "LumaShade"
    private val blocker = "LumaShadeStatusBarBlocker"

    @Before
    fun setUp() {
        ShadeDevice.prepare()
        ShadeDevice.setMotion("balanced", preload = true)
        closeIfOpen()
    }

    private fun closeIfOpen() {
        if (isWindowVisible(shade)) { device.pressBack(); waitFor(3000) { !isWindowVisible(shade) } }
    }

    private fun assertHidden(context: String) {
        assertTrue("$context: shade window still visible", waitFor(3000) { !isWindowVisible(shade) })
        assertFalse("$context: status-bar blocker still visible", isWindowVisible(blocker))
        assertFalse("$context: shade still holds focus", focusedWindow().contains("LumaShade"))
    }

    @Test
    fun dragOpensAndSwipeUpCloses() {
        swipeOpen()
        assertTrue("drag did not open the shade", waitFor(3000) { isWindowVisible(shade) })
        Thread.sleep(600)
        swipeClose()
        assertHidden("swipe-up")
    }

    /**
     * A swipe that starts ON the status bar. Only the accessibility overlay can receive it,
     * so the accessibility service is enabled first. A diagnostics recording is written to
     * logcat (tag LumaDiag) for every run, pass or fail.
     */
    @Test
    fun statusBarSwipeOpensWithAccessibilityService() {
        // The test framework's UiAutomation suspends every accessibility service unless asked
        // not to ("Ui Automation" in dumpsys, "Bound services:{}") — so Luma's service was
        // enabled but never started. Reconnect it in the mode that leaves services running.
        androidx.test.uiautomator.Configurator.getInstance().uiAutomationFlags =
            android.app.UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .getUiAutomation(android.app.UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        val svc = "${ShadeDevice.PKG}/com.supershade.service.SuperShadeAccessibilityService"
        // Android 13+ won't run the accessibility service of an app installed outside an app
        // store until "restricted settings" are allowed for it (the user does this in App info).
        sh("appops set ${ShadeDevice.PKG} ACCESS_RESTRICTED_SETTINGS allow")
        // Toggle off → on so AccessibilityManagerService re-reads the list and binds.
        sh("settings put secure accessibility_enabled 0")
        sh("settings put secure enabled_accessibility_services $svc")
        sh("settings put secure accessibility_enabled 1")
        // Wait for the service to bind and add its top-edge strip window.
        val stripUp = waitFor(10_000) { sh("dumpsys window windows").contains("LumaShadeA11yGestureStrip") }
        val a11yDump = sh("dumpsys accessibility")
        a11yDump.lines().take(80).forEach { android.util.Log.i("LumaDiag", "a11y: $it") }
        android.util.Log.i("LumaDiag", "a11y appops: " + sh("appops get ${ShadeDevice.PKG}").replace('\n', ';'))
        val a11yState = a11yDump.lines()
            .filter { it.contains("lumashade", true) || it.contains("Bound services", true) || it.contains("Enabled services", true) }
            .joinToString(" | ").take(800)
        android.util.Log.i("LumaDiag", "test: strip_window_present=$stripUp a11y=$a11yState")
        assertTrue("accessibility strip window never appeared (a11y: $a11yState)", stripUp)
        sh("am broadcast -a com.lumashade.personal.debug.DIAG_START -p ${ShadeDevice.PKG}")
        Thread.sleep(500)
        try {
            val x = device.displayWidth / 2
            device.swipe(x, 8, x, device.displayHeight * 6 / 10, 40)
            val opened = waitFor(3000) { isWindowVisible(shade) }
            Thread.sleep(800)
            val stillOpen = isWindowVisible(shade)
            android.util.Log.i("LumaDiag", "test: focus_before_back=" + focusedWindow())
            if (opened && stillOpen) device.pressBack()
            var closed = waitFor(3000) { !isWindowVisible(shade) }
            // Known limitation without Shizuku: Android's own pull-down window can keep input
            // focus after it collapses, so it swallows the first Back. A second Back must close
            // the shade. (With Shizuku + Block system shade the pull-down never opens.)
            if (!closed && isWindowVisible(shade)) {
                android.util.Log.i("LumaDiag", "test: first Back swallowed, focus=" + focusedWindow())
                device.pressBack()
                closed = waitFor(3000) { !isWindowVisible(shade) }
            }
            // Stop recording only after Back, so the report shows how Back was handled.
            sh("am broadcast -a com.lumashade.personal.debug.DIAG_STOP -p ${ShadeDevice.PKG}")
            Thread.sleep(800)
            assertTrue("status-bar swipe did not open the shade", opened)
            assertTrue("shade opened from the status bar but closed again by itself", stillOpen)
            assertTrue("after status-bar swipe: two Back presses did not close the shade", closed)
            assertHidden("after status-bar swipe")
        } finally {
            sh("settings put secure enabled_accessibility_services ''")
            sh("settings put secure accessibility_enabled 0")
        }
    }

    @Test
    fun backCloses() {
        broadcastOpen()
        assertTrue(waitFor(3000) { isWindowVisible(shade) })
        Thread.sleep(600)
        device.pressBack()
        assertHidden("back")
    }

    @Test
    fun homeCloses() {
        broadcastOpen()
        assertTrue(waitFor(3000) { isWindowVisible(shade) })
        Thread.sleep(600)
        device.pressHome()
        assertHidden("home")
    }

    @Test
    fun rapidOpenCloseEndsHidden() {
        repeat(8) {
            broadcastOpen(); Thread.sleep(120)
            device.pressBack(); Thread.sleep(120)
        }
        assertHidden("rapid open/close")
        // And it still opens normally afterwards (no stuck phase).
        swipeOpen()
        assertTrue("shade stuck after rapid cycling", waitFor(3000) { isWindowVisible(shade) })
        device.pressBack()
        assertHidden("after rapid")
    }

    @Test
    fun hiddenShadeDoesNotTakeTouches() {
        broadcastOpen(); waitFor(3000) { isWindowVisible(shade) }
        device.pressBack(); assertHidden("close")
        // A tap in the middle of the screen must reach whatever is underneath.
        val before = focusedWindow()
        device.click(device.displayWidth / 2, device.displayHeight / 2)
        Thread.sleep(500)
        assertFalse("hidden shade took focus on tap", focusedWindow().contains("LumaShade"))
        assertFalse(before.contains("LumaShade"))
    }

    @Test
    fun doesNotOpenOverKeyguard() {
        // Make sure a (swipe) lock screen exists, then lock and wake.
        sh("locksettings set-disabled false")
        sh("input keyevent KEYCODE_SLEEP"); Thread.sleep(1000)
        sh("input keyevent KEYCODE_WAKEUP"); Thread.sleep(1000)
        val keyguardShowing = sh("dumpsys window").let {
            it.contains("isKeyguardShowing=true") || it.contains("mKeyguardShowing=true") || it.contains("KeyguardShowing=true")
        }
        org.junit.Assume.assumeTrue("no keyguard on this device", keyguardShowing)
        try {
            broadcastOpen(); Thread.sleep(1200)
            assertFalse("shade opened while the keyguard was showing", isWindowVisible(shade))
        } finally {
            sh("wm dismiss-keyguard"); Thread.sleep(800)
        }
    }

    @Test
    fun recoversAfterOverlayPermissionRevoked() {
        broadcastOpen(); assertTrue(waitFor(3000) { isWindowVisible(shade) })
        sh("appops set ${ShadeDevice.PKG} SYSTEM_ALERT_WINDOW deny")
        Thread.sleep(1500)
        assertFalse("overlay still visible after permission revoked", isWindowVisible(shade))
        sh("appops set ${ShadeDevice.PKG} SYSTEM_ALERT_WINDOW allow")
        Thread.sleep(500)
        broadcastOpen()
        assertTrue("shade did not recover after permission restored", waitFor(4000) { isWindowVisible(shade) })
        device.pressBack()
        assertHidden("after recovery")
    }
}
