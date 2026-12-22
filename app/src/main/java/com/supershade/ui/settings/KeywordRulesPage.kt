package com.supershade.ui.settings

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.supershade.domain.rules.KeywordAction
import com.supershade.domain.rules.KeywordRule
import com.supershade.domain.rules.KeywordRules
import com.supershade.settings.ShadeSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/** Row on the Notifications page that opens [KeywordRulesPage]. */
@Composable
internal fun KeywordRulesEntry(onOpen: () -> Unit, settings: ShadeSettings = koinInject()) {
    val scheme = MaterialTheme.colorScheme
    val count = settings.keywordRules.collectAsState(initial = emptyList()).value.size
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(26.dp),
        color = scheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Keyword rules", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(
                    if (count == 0) "Hide or silence notifications that contain a word"
                    else if (count == 1) "1 rule" else "$count rules",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = scheme.onSurfaceVariant)
        }
    }
}

/**
 * Settings → Notifications → Keyword rules. A notification whose title or text contains a rule's
 * word (any capitalisation) is hidden, sent to Silent, or kept from popping up, in every app or in
 * one chosen app. Calls, alarms and live items are never affected. Rules are your own words, so
 * they are part of the settings backup. "Try it" shows what the saved rules would do to a sample.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KeywordRulesPage(settings: ShadeSettings = koinInject()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val rules by settings.keywordRules.collectAsState(initial = emptyList())
    var word by remember { mutableStateOf("") }
    var action by remember { mutableStateOf(KeywordAction.SILENT) }
    var appScope by remember { mutableStateOf<String?>(null) }
    var pickerOpen by remember { mutableStateOf(false) }
    var sample by remember { mutableStateOf("") }

    // Launchable apps (found through the launcher <queries> entry the app already has).
    val apps by produceState<List<Pair<String, String>>>(emptyList()) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .filter { it.first != context.packageName }
                .distinctBy { it.first }
                .sortedBy { it.second.lowercase() }
        }
    }
    fun appName(pkg: String?): String = if (pkg == null) "Any app" else apps.firstOrNull { it.first == pkg }?.second ?: pkg

    val full = rules.size >= KeywordRules.MAX_RULES
    val canAdd = word.isNotBlank() && !full

    fun add() {
        if (!canAdd) return
        val next = rules + KeywordRule(word.trim(), action.id, appScope)
        word = ""
        scope.launch { settings.setKeywordRules(next) }
    }

    Text(
        "Choose a word or phrase and what Luma does with notifications that contain it, in any app or " +
            "just one. Calls and alarms are never affected.",
        style = MaterialTheme.typography.bodyMedium,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )

    Surface(shape = RoundedCornerShape(26.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = word,
                onValueChange = { word = it.take(KeywordRules.MAX_TEXT) },
                singleLine = true,
                label = { Text("Word or phrase") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KeywordAction.entries.forEach { a ->
                    FilterChip(selected = action == a, onClick = { action = a }, label = { Text(a.label) })
                }
            }
            Text(action.description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            OutlinedButton(onClick = { pickerOpen = true }) { Text("Applies to: ${appName(appScope)}") }
            Button(onClick = { add() }, enabled = canAdd) { Text(if (full) "Rule limit reached" else "Add rule") }
        }
    }

    rules.forEach { rule ->
        Surface(shape = RoundedCornerShape(20.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(rule.text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${rule.keywordAction.label} · ${appName(rule.packageName)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { scope.launch { settings.setKeywordRules(rules - rule) } }) {
                    Icon(Icons.Default.Close, contentDescription = "Remove rule ${rule.text}")
                }
            }
        }
    }

    if (rules.isNotEmpty()) {
        val hit = if (sample.isBlank()) null else KeywordRules.matchingRule(rules, appScope.orEmpty(), sample, "")
        Surface(shape = RoundedCornerShape(26.dp), color = scheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Try it", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                OutlinedTextField(
                    value = sample,
                    onValueChange = { sample = it.take(200) },
                    label = { Text("Type a sample notification") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    when {
                        sample.isBlank() -> "Type some text to see which of your rules would catch it."
                        hit != null -> "Caught by \"${hit.text}\": ${hit.keywordAction.label.lowercase()} (${appName(hit.packageName)})."
                        else -> "No rule matches this."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (hit != null) scheme.primary else scheme.onSurfaceVariant,
                )
                Text(
                    "Testing as: ${appName(appScope)}. App-specific rules only match when you choose that app under \"Applies to\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }

    if (pickerOpen) {
        var query by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pickerOpen = false },
            title = { Text("Applies to") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text("Search apps") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        item {
                            PickerRow("Any app", appScope == null) { appScope = null; pickerOpen = false }
                        }
                        items(apps.filter { query.isBlank() || it.second.contains(query, ignoreCase = true) }, key = { it.first }) { (pkg, label) ->
                            PickerRow(label, appScope == pkg) { appScope = pkg; pickerOpen = false }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickerOpen = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun PickerRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
