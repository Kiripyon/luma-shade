package com.supershade.util

/** Characters that draw nothing: emails use long runs of them to pad their preview text. */
private fun Char.isPadding(): Boolean =
    isWhitespace() || Character.isSpaceChar(this) || this == '\u034F' || this == '\u00AD' ||
        this == '\u180E' || this in '\u200B'..'\u200F' || this in '\u2060'..'\u2064' ||
        this == '\u2800' || this == '\u3164' || this == '\uFEFF'

/**
 * Removes padding that would stretch a card: blank or invisible-only lines are collapsed to one
 * between paragraphs, and dropped from both ends.
 */
fun cleanNotificationText(raw: String): String {
    val out = mutableListOf<String>()
    var gap = false
    for (line in raw.lines()) {
        val visible = line.trimEnd { it.isPadding() }
        if (visible.isEmpty()) {
            gap = out.isNotEmpty()
        } else {
            if (gap) out.add("")
            gap = false
            out.add(visible)
        }
    }
    return out.joinToString("\n").trim()
}
