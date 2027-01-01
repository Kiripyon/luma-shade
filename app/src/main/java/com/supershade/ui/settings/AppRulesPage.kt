package com.supershade.ui.settings

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.supershade.domain.rules.AppAlert
import com.supershade.domain.rules.AppGrouping
import com.supershade.domain.rules.AppRule
import com.supershade.settings.ShadeSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

/** Asks the settings screen to open a page (and optionally one app on App rules), e.g. from the shade. */
object SettingsNav {
    var request by mutableStateOf<Pair<String, String?>?>(null)

    const val EXTRA_PAGE = "luma_open_page"
    const val EXTRA_APP = "luma_open_app"

    fun fromIntent(intent: Intent?) {
        val page = intent?.getStringExtra(EXTRA_PAGE) ?: return
        request = page to intent.getStringExtra(EXTRA_APP)
    }
}

private data class LauncherApp(val packageName: String, val label: String)

/**
 * Settings → Notifications → App rules. One row per launchable app (found through the existing
 * launcher <queries> entry, no extra permission); tap a row to choose its alerts and grouping.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppRulesPage(focusPackage: String?, settings: ShadeSettings = koinInject()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rules by settings.appRules.collectAsState(initial = emptyMap())
    val apps by produceState<List<LauncherApp>?>(null) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(launcher, 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .filter { it.first != context.packageName }
                .distinctBy { it.first }
                .map { LauncherApp(it.first, it.second) }
        }
    }
    val recent by produceState<Map<String, Long>>(emptyMap()) {
        value = withContext(Dispatchers.IO) { com.supershade.domain.rules.RecentApps.all(context) }
    }
    val dayAgo = remember { System.currentTimeMillis() - 24 * 60 * 60_000L }
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(focusPackage) }
    LaunchedEffect(focusPackage) { if (focusPackage != null) open = focusPackage }

    Text(
        "Choose how each app's notifications behave in Luma. Android's own notification settings still apply.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )

    if (rules.values.any { it.alert == com.supershade.domain.rules.AppAlert.DIGEST }) DigestTimesCard(settings)

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        placeholder = { Text("Search apps") },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
    )

    val list = apps
    if (list == null) {
        Text("Loading apps…", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(4.dp))
        return
    }
    // The app opened from the shade first, then apps with a rule, then apps that notified you in
    // the last day (newest first), then everything A–Z.
    val shown = list
        .filter { query.isBlank() || it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true) }
        .sortedWith(
            compareByDescending<LauncherApp> { it.packageName == focusPackage }
                .thenByDescending { rules[it.packageName]?.isDefault == false }
                .thenByDescending { (recent[it.packageName] ?: 0L).takeIf { t -> t >= dayAgo } ?: 0L }
                .thenBy { it.label.lowercase() },
        )

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 6.dp)) {
            if (shown.isEmpty()) {
                Text("No apps match", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp))
            }
            shown.forEach { app ->
                val rule = rules[app.packageName] ?: AppRule()
                val isOpen = open == app.packageName
                AppRuleRow(
                    app = app,
                    rule = rule,
                    lastNotified = recent[app.packageName]?.takeIf { it >= dayAgo },
                    open = isOpen,
                    onToggle = { open = if (isOpen) null else app.packageName },
                    onChange = { newRule -> scope.launch { settings.setAppRule(app.packageName, newRule) } },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppRuleRow(
    app: LauncherApp,
    rule: AppRule,
    lastNotified: Long?,
    open: Boolean,
    onToggle: () -> Unit,
    onChange: (AppRule) -> Unit,
) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.packageManager.getApplicationIcon(app.packageName).toBitmap(96, 96).asImageBitmap()
            }.getOrNull()
        }
    }
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(38.dp)) {
                icon?.let { Image(it, contentDescription = null, modifier = Modifier.size(38.dp)) }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row {
                    Text(
                        rule.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (rule.isDefault) scheme.onSurfaceVariant else scheme.primary,
                    )
                    if (lastNotified != null) {
                        Text(
                            " · notified " + android.text.format.DateUtils.getRelativeTimeSpanString(
                                lastNotified, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS,
                            ).toString().replaceFirstChar { it.lowercase() },
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(
                Modifier.fillMaxWidth().padding(start = 70.dp, end = 18.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Alerts", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppAlert.entries.forEach { a ->
                        RuleChip(a.label, rule.alert == a) { onChange(rule.copy(alert = a)) }
                    }
                }
                Text(rule.alert.description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text("Grouping", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppGrouping.entries.forEach { g ->
                        RuleChip(g.label, rule.grouping == g) { onChange(rule.copy(grouping = g)) }
                    }
                }
                Text(
                    when (rule.grouping) {
                        AppGrouping.DEFAULT -> "Follows Group by app"
                        AppGrouping.TOGETHER -> "All its notifications stack into one card"
                        AppGrouping.SEPARATE -> "Every notification gets its own card"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RuleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
        } else null,
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(),
    )
}

/** Row on the Notifications page that opens App rules. */
@Composable
internal fun AppRulesEntry(onOpen: () -> Unit, settings: ShadeSettings = koinInject()) {
    val scheme = MaterialTheme.colorScheme
    val ruleCount = settings.appRules.collectAsState(initial = emptyMap()).value.size
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(26.dp),
        color = scheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("App rules", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(
                    if (ruleCount == 0) "Pop-ups, silent and grouping for each app"
                    else if (ruleCount == 1) "1 app has a rule" else "$ruleCount apps have rules",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Default.ChevronRight, null, tint = scheme.onSurfaceVariant)
        }
    }
}

/** Settings → Now bar & pop-ups: a time range with no pop-ups (calls and alarms still show). */
@Composable
internal fun QuietHoursCard(settings: ShadeSettings = koinInject()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val q by settings.quietHours.collectAsState(initial = com.supershade.domain.rules.QuietHours())
    val scheme = MaterialTheme.colorScheme
    val is24h = android.text.format.DateFormat.is24HourFormat(context)
    fun label(min: Int): String {
        val t = java.time.LocalTime.of(min / 60, min % 60)
        return t.format(java.time.format.DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a"))
    }
    fun pick(current: Int, onPicked: (Int) -> Unit) {
        android.app.TimePickerDialog(context, { _, h, m -> onPicked(h * 60 + m) }, current / 60, current % 60, is24h).show()
    }
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = scheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .clickable { scope.launch { settings.setQuietHours(q.copy(enabled = !q.enabled)) } }
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Quiet hours", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(
                        if (q.enabled) "No pop-ups from ${label(q.startMin)} to ${label(q.endMin)}. Calls and alarms still show."
                        else "Pause pop-ups overnight. Notifications still arrive in the shade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(
                    checked = q.enabled,
                    onCheckedChange = { on -> scope.launch { settings.setQuietHours(q.copy(enabled = on)) } },
                )
            }
            AnimatedVisibility(q.enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TimeBox("Starts", label(q.startMin), Modifier.weight(1f)) {
                            pick(q.startMin) { m -> scope.launch { settings.setQuietHours(q.copy(startMin = m)) } }
                        }
                        TimeBox("Ends", label(q.endMin), Modifier.weight(1f)) {
                            pick(q.endMin) { m -> scope.launch { settings.setQuietHours(q.copy(endMin = m)) } }
                        }
                    }
                    val notifManager = context.getSystemService(android.app.NotificationManager::class.java)
                    var dndAccess by remember { mutableStateOf(notifManager?.isNotificationPolicyAccessGranted == true) }
                    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
                    androidx.compose.runtime.DisposableEffect(lifecycle) {
                        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                dndAccess = notifManager?.isNotificationPolicyAccessGranted == true
                            }
                        }
                        lifecycle.addObserver(observer)
                        onDispose { lifecycle.removeObserver(observer) }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .clickable { scope.launch { settings.setQuietHours(q.copy(dnd = !q.dnd)) } }
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Also turn on Do Not Disturb", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                "Priority only for the same hours, switched off again at the end. Luma leaves it alone if it was already on.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        androidx.compose.material3.Switch(
                            checked = q.dnd,
                            onCheckedChange = { on -> scope.launch { settings.setQuietHours(q.copy(dnd = on)) } },
                        )
                    }
                    if (q.dnd && !dndAccess) {
                        Text(
                            "Luma needs Do Not Disturb access to do this.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            },
                        ) { Text("Allow access") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeBox(title: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = scheme.surfaceContainerHighest, modifier = modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

/** When digest apps' notifications are shown (two times a day). */
@Composable
private fun DigestTimesCard(settings: ShadeSettings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val times by settings.digestTimes.collectAsState(initial = listOf(12 * 60, 18 * 60))
    val is24h = android.text.format.DateFormat.is24HourFormat(context)
    fun label(min: Int): String = java.time.LocalTime.of(min / 60, min % 60)
        .format(java.time.format.DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a"))
    val slots = (times + listOf(12 * 60, 18 * 60)).take(2)
    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Digest times", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(horizontal = 4.dp))
            Text("Apps set to Digest wait quietly and appear together at these times.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                slots.forEachIndexed { i, m ->
                    TimeBox(if (i == 0) "First" else "Second", label(m), Modifier.weight(1f)) {
                        android.app.TimePickerDialog(context, { _, h, min ->
                            val updated = slots.toMutableList().also { it[i] = h * 60 + min }
                            scope.launch { settings.setDigestTimes(updated) }
                        }, m / 60, m % 60, is24h).show()
                    }
                }
            }
        }
    }
}
