package com.supershade.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeywordRulesTest {

    private val sale = KeywordRule("sale", KeywordAction.HIDE.id)
    private val shipped = KeywordRule("has shipped", KeywordAction.SILENT.id, "com.shop")
    private val promo = KeywordRule("promo", KeywordAction.NO_POPUPS.id)

    @Test
    fun matchesInTitleOrBodyIgnoringCase() {
        assertEquals(KeywordAction.HIDE, KeywordRules.match(listOf(sale), "a", "Big SALE today", ""))
        assertEquals(KeywordAction.HIDE, KeywordRules.match(listOf(sale), "a", "Hi", "end of season Sale"))
        assertNull(KeywordRules.match(listOf(sale), "a", "Hello", "nothing here"))
    }

    @Test
    fun appScopedRuleOnlyAppliesToThatApp() {
        assertEquals(KeywordAction.SILENT, KeywordRules.match(listOf(shipped), "com.shop", "Order", "Your order has shipped"))
        assertNull(KeywordRules.match(listOf(shipped), "com.other", "Order", "Your order has shipped"))
    }

    @Test
    fun strongestActionWins() {
        val all = listOf(promo, shipped, sale)
        assertEquals(KeywordAction.HIDE, KeywordRules.match(all, "com.shop", "Sale promo", "has shipped"))
        assertEquals(KeywordAction.SILENT, KeywordRules.match(all, "com.shop", "Order", "has shipped"))
        assertEquals(KeywordAction.NO_POPUPS, KeywordRules.match(all, "com.shop", "A promo", ""))
    }

    @Test
    fun matchingRuleReturnsTheStrongestOrFirstOfEqualStrength() {
        val a = KeywordRule("alpha", KeywordAction.SILENT.id)
        val b = KeywordRule("beta", KeywordAction.SILENT.id)
        assertEquals(a, KeywordRules.matchingRule(listOf(a, b), "x", "alpha beta", ""))
        assertEquals(sale, KeywordRules.matchingRule(listOf(a, sale), "x", "alpha sale", ""))
        assertNull(KeywordRules.matchingRule(listOf(a, b), "x", "gamma", ""))
    }

    @Test
    fun emptyRulesNeverMatch() {
        assertNull(KeywordRules.match(emptyList(), "a", "sale", "sale"))
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val rules = listOf(sale, shipped, promo)
        assertEquals(rules, KeywordRules.decode(KeywordRules.encode(rules)))
    }

    @Test
    fun cleanTrimsDropsBlanksAndDuplicates() {
        val cleaned = KeywordRules.clean(
            listOf(
                KeywordRule("  Sale  ", "hide"),
                KeywordRule("sale", "hide"),
                KeywordRule("   ", "hide"),
                KeywordRule("x", "silent", "  "),
            ),
        )
        assertEquals(listOf(KeywordRule("Sale", "hide"), KeywordRule("x", "silent", null)), cleaned)
    }

    @Test
    fun limitsTextLengthAndCount() {
        val long = KeywordRules.clean(listOf(KeywordRule("a".repeat(200))))
        assertEquals(KeywordRules.MAX_TEXT, long.single().text.length)
        val many = KeywordRules.clean((1..80).map { KeywordRule("k$it") })
        assertEquals(KeywordRules.MAX_RULES, many.size)
    }

    @Test
    fun badInputDecodesToEmpty() {
        assertTrue(KeywordRules.decode(null).isEmpty())
        assertTrue(KeywordRules.decode("").isEmpty())
        assertTrue(KeywordRules.decode("not json").isEmpty())
    }

    @Test
    fun unknownActionFallsBackToSilent() {
        assertEquals(KeywordAction.SILENT, KeywordRule("x", "bogus").keywordAction)
    }
}
