package com.supershade.domain.rules

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** How Luma treats one app's notifications. */
enum class AppAlert(val id: String, val label: String, val description: String) {
    DEFAULT("default", "Default", "Follows your pop-up and section settings"),
    NO_POPUPS("no_popups", "No pop-ups", "Still in the shade, never pops up"),
    SILENT("silent", "Silent", "Goes to Silent and never pops up"),
    DIGEST("digest", "Digest", "Held quietly and shown together at your digest times"),
    HIDDEN("hidden", "Hidden", "Not shown in Luma at all");

    companion object {
        fun from(id: String?): AppAlert = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/** Whether one app's notifications stack into a group card, overriding Group by app. */
enum class AppGrouping(val id: String, val label: String) {
    DEFAULT("", "Default"),
    TOGETHER("g", "Together"),
    SEPARATE("s", "Separate");

    companion object {
        fun from(id: String?): AppGrouping = entries.firstOrNull { it.id.isNotEmpty() && it.id == id } ?: DEFAULT
    }
}

/** One app's rule. */
data class AppRule(val alert: AppAlert = AppAlert.DEFAULT, val grouping: AppGrouping = AppGrouping.DEFAULT) {
    val isDefault: Boolean get() = alert == AppAlert.DEFAULT && grouping == AppGrouping.DEFAULT

    val summary: String
        get() {
            val parts = buildList {
                if (alert != AppAlert.DEFAULT) add(alert.label)
                if (grouping == AppGrouping.TOGETHER) add("always grouped")
                if (grouping == AppGrouping.SEPARATE) add("never grouped")
            }
            return if (parts.isEmpty()) "Default" else parts.joinToString(" · ").replaceFirstChar { it.uppercase() }
        }
}

/**
 * The current per-app rules, readable from anywhere (feed grouping, the view model's filter,
 * the pop-up decision in ShadeService). Filled from ShadeSettings.appRules by the view model.
 * Snapshot state, so the feed regroups as soon as a rule changes.
 */
object AppRules {
    var current: Map<String, AppRule> by mutableStateOf(emptyMap())

    fun of(packageName: String): AppRule = current[packageName] ?: AppRule()

    /** "pkg=silent|g,pkg2=no_popups,pkg3=default|s" — compact and stable for backups. */
    fun encode(rules: Map<String, AppRule>): String =
        rules.filterValues { !it.isDefault }.entries.sortedBy { it.key }.joinToString(",") { (pkg, r) ->
            pkg + "=" + r.alert.id + if (r.grouping != AppGrouping.DEFAULT) "|" + r.grouping.id else ""
        }

    fun decode(raw: String?): Map<String, AppRule> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(",").mapNotNull { entry ->
            val pkg = entry.substringBefore("=").trim()
            if (pkg.isEmpty() || !entry.contains("=")) return@mapNotNull null
            val value = entry.substringAfter("=")
            val grouping = if (value.contains("|")) AppGrouping.from(value.substringAfter("|")) else AppGrouping.DEFAULT
            pkg to AppRule(AppAlert.from(value.substringBefore("|")), grouping)
        }.toMap()
    }
}
