package com.supershade.domain.rules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutPresetsTest {

    private fun p(name: String, data: String = "{}") = LayoutPreset(name, data)

    @Test
    fun upsertAddsNewPresets() {
        assertEquals(listOf(p("Work")), LayoutPresets.upsert(emptyList(), p("Work")))
        assertEquals(listOf(p("Work"), p("Night")), LayoutPresets.upsert(listOf(p("Work")), p("Night")))
    }

    @Test
    fun upsertReplacesSameNameIgnoringCase() {
        val out = LayoutPresets.upsert(listOf(p("Work", "a"), p("Night")), p("work", "b"))
        assertEquals(listOf(p("work", "b"), p("Night")), out)
    }

    @Test
    fun upsertTrimsNamesAndIgnoresBlank() {
        assertEquals(listOf(p("Work")), LayoutPresets.upsert(emptyList(), p("  Work  ")))
        assertTrue(LayoutPresets.upsert(emptyList(), p("   ")).isEmpty())
        assertEquals(LayoutPresets.MAX_NAME, LayoutPresets.upsert(emptyList(), p("x".repeat(80))).single().name.length)
    }

    @Test
    fun fullListRefusesNewNamesButStillReplaces() {
        val full = (1..LayoutPresets.MAX_PRESETS).map { p("p$it") }
        assertEquals(full, LayoutPresets.upsert(full, p("extra")))
        assertEquals("changed", LayoutPresets.upsert(full, p("P1", "changed")).first().data)
    }

    @Test
    fun removeIgnoresCase() {
        assertEquals(listOf(p("Night")), LayoutPresets.remove(listOf(p("Work"), p("Night")), "WORK"))
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val list = listOf(p("Work", """{"theme":{"t":"s","v":"glass"}}"""), p("Night"))
        assertEquals(list, LayoutPresets.decode(LayoutPresets.encode(list)))
    }

    @Test
    fun decodeCleansBadInput() {
        assertTrue(LayoutPresets.decode(null).isEmpty())
        assertTrue(LayoutPresets.decode("nope").isEmpty())
        val messy = LayoutPresets.encode(listOf(p(" A "), p("a"), p("  ")))
        assertEquals(listOf("A"), LayoutPresets.decode(messy).map { it.name })
    }
}
