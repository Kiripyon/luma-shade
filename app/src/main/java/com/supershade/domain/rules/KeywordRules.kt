package com.supershade.domain.rules

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/** What a matching keyword rule does. Ordered strongest first: a hidden match beats a silent one. */
enum class KeywordAction(val id: String, val label: String, val description: String) {
    HIDE("hide", "Hide", "Not shown in Luma at all"),
    SILENT("silent", "Silent", "Goes to Silent and never pops up"),
    NO_POPUPS("no_popups", "No pop-ups", "Still in the shade, never pops up");

    companion object {
        fun from(id: String?): KeywordAction? = entries.firstOrNull { it.id == id }
    }
}

/**
 * One keyword rule. Matches when [text] appears (ignoring case) in a notification's title or body.
 * [packageName] limits it to one app; null means every app.
 */
@Serializable
data class KeywordRule(
    val text: String,
    val action: String = KeywordAction.SILENT.id,
    val packageName: String? = null,
) {
    val keywordAction: KeywordAction get() = KeywordAction.from(action) ?: KeywordAction.SILENT
}

/**
 * Keyword rules, readable from anywhere (feed filter, pop-up decision). Filled from
 * ShadeSettings.keywordRules by the view model. The rule text is the user's own words and holds
 * no notification content, so it is safe to include in the settings backup.
 */
object KeywordRules {
    const val MAX_RULES = 50
    const val MAX_TEXT = 60

    var current: List<KeywordRule> by mutableStateOf(emptyList())

    private val json = Json { ignoreUnknownKeys = true }

    /** Trims, drops blanks and duplicates, and caps length and count. */
    fun clean(rules: List<KeywordRule>): List<KeywordRule> =
        rules.mapNotNull { r ->
            val t = r.text.trim().take(MAX_TEXT)
            if (t.isEmpty()) null else r.copy(text = t, packageName = r.packageName?.trim()?.ifEmpty { null })
        }.distinctBy { Triple(it.text.lowercase(), it.action, it.packageName) }.take(MAX_RULES)

    fun encode(rules: List<KeywordRule>): String = json.encodeToString(clean(rules))

    fun decode(raw: String?): List<KeywordRule> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { clean(json.decodeFromString<List<KeywordRule>>(raw)) }.getOrDefault(emptyList())
    }

    /**
     * The rule that decides what happens to this notification: the matching rule with the
     * strongest action (the first listed one if several are equally strong), or null if none matches.
     */
    fun matchingRule(
        rules: List<KeywordRule>,
        packageName: String,
        title: String,
        text: String,
    ): KeywordRule? {
        var best: KeywordRule? = null
        for (r in rules) {
            if (r.packageName != null && r.packageName != packageName) continue
            if (!title.contains(r.text, ignoreCase = true) && !text.contains(r.text, ignoreCase = true)) continue
            if (best == null || r.keywordAction.ordinal < best.keywordAction.ordinal) best = r
        }
        return best
    }

    /** The strongest action of any rule that matches this notification, or null if none does. */
    fun match(
        rules: List<KeywordRule>,
        packageName: String,
        title: String,
        text: String,
    ): KeywordAction? = matchingRule(rules, packageName, title, text)?.keywordAction

    fun matchCurrent(packageName: String, title: String, text: String): KeywordAction? =
        match(current, packageName, title, text)
}
