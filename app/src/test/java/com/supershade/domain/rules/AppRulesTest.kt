package com.supershade.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppRulesTest {

    @Test
    fun encodeSortsByPackageAndDropsDefaults() {
        val rules = mapOf(
            "b.pkg" to AppRule(AppAlert.SILENT, AppGrouping.TOGETHER),
            "a.pkg" to AppRule(AppAlert.HIDDEN),
            "c.pkg" to AppRule(),
        )
        assertEquals("a.pkg=hidden,b.pkg=silent|g", AppRules.encode(rules))
    }

    @Test
    fun decodeRoundTrip() {
        val rules = mapOf(
            "a.pkg" to AppRule(AppAlert.HIDDEN),
            "b.pkg" to AppRule(AppAlert.SILENT, AppGrouping.TOGETHER),
            "d.pkg" to AppRule(AppAlert.DIGEST, AppGrouping.SEPARATE),
        )
        assertEquals(rules, AppRules.decode(AppRules.encode(rules)))
    }

    @Test
    fun groupingOnlyRuleSurvives() {
        val rules = mapOf("x.pkg" to AppRule(AppAlert.DEFAULT, AppGrouping.SEPARATE))
        assertEquals("x.pkg=default|s", AppRules.encode(rules))
        assertEquals(rules, AppRules.decode("x.pkg=default|s"))
    }

    @Test
    fun decodeIgnoresJunkAndUnknownValues() {
        val decoded = AppRules.decode("junk,=x,p=bogus|zzz")
        assertEquals(mapOf("p" to AppRule()), decoded)
        assertTrue(AppRules.decode(null).isEmpty())
        assertTrue(AppRules.decode("  ").isEmpty())
    }

    @Test
    fun summaryText() {
        assertEquals("Default", AppRule().summary)
        assertEquals("Silent · always grouped", AppRule(AppAlert.SILENT, AppGrouping.TOGETHER).summary)
        assertEquals("Never grouped", AppRule(AppAlert.DEFAULT, AppGrouping.SEPARATE).summary)
        assertTrue(AppRule().isDefault)
        assertFalse(AppRule(AppAlert.DIGEST).isDefault)
    }
}
