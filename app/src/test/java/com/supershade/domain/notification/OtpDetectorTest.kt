package com.supershade.domain.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpDetectorTest {

    @Test
    fun plainSixDigitCode() {
        assertEquals("123456", OtpDetector.extractOtp("Bank", "Your verification code is 123456"))
    }

    @Test
    fun prefixedCodeKeepsItsPrefix() {
        assertEquals("G-123456", OtpDetector.extractOtp("Google", "G-123456 is your Google verification code"))
    }

    @Test
    fun hyphenatedCode() {
        assertEquals("123-456", OtpDetector.extractOtp("App", "Your code is 123-456"))
    }

    @Test
    fun triggerWordIsCaseInsensitive() {
        assertEquals("482913", OtpDetector.extractOtp("", "OTP 482913"))
    }

    @Test
    fun noTriggerWordMeansNoCode() {
        assertNull(OtpDetector.extractOtp("Maps", "Meet at 1234 Main St"))
    }

    @Test
    fun blankContentMeansNoCode() {
        assertNull(OtpDetector.extractOtp("", ""))
        assertNull(OtpDetector.extractOtp("  ", "  ", " "))
    }

    @Test
    fun yearAwayFromKeywordIsSkipped() {
        val filler = "lorem ipsum dolor sit amet consectetur adipiscing elit sed do"
        val text = "Verification $filler 2024 $filler 884422"
        assertEquals("884422", OtpDetector.extractOtp("", text))
    }

    @Test
    fun yearNextToKeywordIsKept() {
        assertEquals("2024", OtpDetector.extractOtp("", "Your code: 2024"))
    }

    @Test
    fun vipAlertDetection() {
        assertTrue(OtpDetector.isVipAlert("Security alert", "New sign-in"))
        assertTrue(OtpDetector.isVipAlert("Bank", "Unauthorized transaction"))
        assertFalse(OtpDetector.isVipAlert("Lunch", "See you at noon"))
    }
}
