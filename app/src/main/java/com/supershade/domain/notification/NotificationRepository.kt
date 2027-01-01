package com.supershade.domain.notification

import android.service.notification.StatusBarNotification
import com.supershade.domain.notification.model.ShadeCategory
import com.supershade.domain.notification.model.ShadeNotification
import com.supershade.domain.notification.model.toShadeNotification
import com.supershade.settings.ClassificationMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DismissedNotificationRecord(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val dismissedTime: Long = System.currentTimeMillis(),
    val category: ShadeCategory = ShadeCategory.All,
    val isClearable: Boolean = true,
    val channelId: String? = null,
    /** NotificationListenerService.REASON_* code, or 0 when unknown. */
    val removalReason: Int = 0,
)

private const val SNOOZE_GRACE_MS = 30_000L

data class SnoozeRecord(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val untilTimestamp: Long,
    val shadeNotification: ShadeNotification? = null,
)

class NotificationRepository(
    val adaptiveLoop: AdaptivePriorityLoop? = null,
    private val store: PinSnoozeStore? = null,
    /** Text drawn by a notification's own layout; null if there's no way to read it. */
    private val readCustomLayout: ((android.widget.RemoteViews) -> List<String>)? = null,
) {

    companion object {
        /** How many dismissed notifications the history keeps (in memory and, if enabled, on disk). */
        const val HISTORY_CAP = 200

        /**
         * Packages for voice recorder and audio recording tools.
         * Their ongoing recording notifications are routed to the Media Card instead of the feed.
         */
        val VOICE_RECORDER_PACKAGES = setOf(
            "com.sec.android.app.voicenote",
            "com.samsung.android.voicenote",
            "com.samsung.android.app.voicerecorder",
            "com.samsung.android.voiceserviceplatform",
            "com.google.android.apps.recorder",
        )

        private val MEDIA_ONLY_PACKAGES = VOICE_RECORDER_PACKAGES

        /**
         * Returns true if [sbn] is an ongoing notification from a known media/recording app.
         */
        private fun isMediaOnlyNotification(sbn: android.service.notification.StatusBarNotification): Boolean {
            if (sbn.packageName !in MEDIA_ONLY_PACKAGES) return false
            val flags = sbn.notification?.flags ?: return false
            return (flags and android.app.Notification.FLAG_ONGOING_EVENT) != 0
        }
    }

    private val categoryEngine = CategoryEngine()
    private var currentClassificationMode: ClassificationMode = ClassificationMode.ONE_UI
    private var currentAppOverrides: Map<String, ShadeCategory> = emptyMap()
    private val activeSbns = java.util.concurrent.ConcurrentHashMap<String, StatusBarNotification>()

    private val _notifications = MutableStateFlow<List<ShadeNotification>>(emptyList())
    val notifications: StateFlow<List<ShadeNotification>> = _notifications.asStateFlow()

    fun updateClassificationConfig(mode: ClassificationMode, overrides: Map<String, ShadeCategory>) {
        currentClassificationMode = mode
        currentAppOverrides = overrides
        _notifications.update { current ->
            val updated = current.map { note ->
                val sbn = activeSbns[note.key]
                val newCategory = if (sbn != null) {
                    categoryEngine.categorize(sbn, mode, overrides, adaptiveLoop)
                } else {
                    overrides[note.packageName] ?: note.category
                }
                note.copy(category = newCategory)
            }
            sortNotifications(updated)
        }
    }

    private val _dismissedHistory = MutableStateFlow<List<DismissedNotificationRecord>>(emptyList())
    val dismissedHistory: StateFlow<List<DismissedNotificationRecord>> = _dismissedHistory.asStateFlow()

    private val _voiceRecorderNotification = MutableStateFlow<ShadeNotification?>(null)
    val voiceRecorderNotification: StateFlow<ShadeNotification?> = _voiceRecorderNotification.asStateFlow()

    private val _newNotifications = MutableSharedFlow<ShadeNotification>(extraBufferCapacity = 16)
    val newNotifications: SharedFlow<ShadeNotification> = _newNotifications.asSharedFlow()

    /** Keys of notifications that just went away (hung-up call, cancelled by the app, resynced). */
    private val _removedKeys = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val removedKeys: SharedFlow<String> = _removedKeys.asSharedFlow()

    /** True while Android still lists this notification as posted. */
    fun isActive(key: String): Boolean = activeSbns.containsKey(key)

    // Pinned notifications: user-selected alerts anchored at top of feed, immune to Clear all
    private val _pinnedKeys = MutableStateFlow(store?.loadPins() ?: emptySet())
    val pinnedKeys: StateFlow<Set<String>> = _pinnedKeys.asStateFlow()

    // Accidental dismiss undo buffer (holds last user-dismissed notification for instant restore)
    private val _lastDismissed = MutableStateFlow<ShadeNotification?>(null)
    val lastDismissed: StateFlow<ShadeNotification?> = _lastDismissed.asStateFlow()

    // Smart Snoozed records
    private val _snoozedRecords = MutableStateFlow<List<SnoozeRecord>>(emptyList())
    val snoozedRecords: StateFlow<List<SnoozeRecord>> = _snoozedRecords.asStateFlow()

    // Set by NotificationCollector when the listener service is connected.
    var canceller: ((String) -> Unit)? = null
    var snoozer: ((String, Long) -> Unit)? = null
    var clearAller: ((List<String>) -> Unit)? = null

    // Cards put back by Undo/unsnooze that Android may not list; reconcile must leave them.
    private val restoredKeys = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    // key → timestamp when snooze expires; in-memory only, reset on service restart
    private val snoozedUntil = java.util.concurrent.ConcurrentHashMap<String, Long>()

    /** A pin removed by the last dismiss, so Undo can put it back. */
    private var unpinnedByDismiss: String? = null

    init {
        // Only keys and times are saved; titles come back from Android in restoreSnoozed().
        store?.loadSnoozes(System.currentTimeMillis())?.forEach { (key, until) ->
            snoozedUntil[key] = until
            _snoozedRecords.update { it + SnoozeRecord(key, PinSnoozeCodec.packageOf(key), "", "", until) }
        }
    }

    private fun saveSnoozes() { store?.saveSnoozes(snoozedUntil.toMap()) }

    private fun unpinDismissed(key: String) {
        unpinnedByDismiss = null
        if (key !in _pinnedKeys.value) return
        unpinnedByDismiss = key
        _pinnedKeys.update { it - key }
        store?.savePins(_pinnedKeys.value)
    }

    /**
     * Refills cards for snoozes saved before a restart from Android's own snoozed list, and drops
     * the ones Android no longer holds.
     */
    fun restoreSnoozed(snoozed: List<StatusBarNotification>) {
        val byKey = snoozed.associateBy { it.key }
        val now = System.currentTimeMillis()
        _snoozedRecords.update { records ->
            records.mapNotNull { record ->
                if (record.shadeNotification != null) return@mapNotNull record
                val sbn = byKey[record.key]
                if (sbn == null || record.untilTimestamp <= now) return@mapNotNull null
                val category = categoryEngine.categorize(sbn, currentClassificationMode, currentAppOverrides, adaptiveLoop)
                val note = sbn.toShadeNotification(category)
                record.copy(title = note.title, text = note.text, shadeNotification = note)
            }
        }
        val listed = _snoozedRecords.value.map { it.key }.toSet()
        if (snoozedUntil.keys.removeAll { it !in listed && it !in byKey }) saveSnoozes()
    }

    private fun sortNotifications(list: List<ShadeNotification>): List<ShadeNotification> {
        val pinned = _pinnedKeys.value
        return list.sortedWith(
            compareByDescending<ShadeNotification> { it.key in pinned }
                .thenByDescending { it.postTime }
        )
    }

    fun togglePin(key: String) {
        val willPin = key !in _pinnedKeys.value
        _pinnedKeys.update { current ->
            if (key in current) current - key else current + key
        }
        store?.savePins(_pinnedKeys.value)
        _notifications.update { sortNotifications(it) }
        val note = _notifications.value.find { it.key == key }
        if (note != null) {
            adaptiveLoop?.recordInteraction(
                note.packageName,
                note.channelId,
                if (willPin) NotificationInteractionType.PIN else NotificationInteractionType.UNPIN,
            )
        }
    }

    fun isPinned(key: String): Boolean = key in _pinnedKeys.value

    fun snooze(key: String, delayMs: Long) {
        val until = System.currentTimeMillis() + delayMs
        snoozedUntil[key] = until
        saveSnoozes()
        val note = _notifications.value.find { it.key == key }
        if (note != null) {
            adaptiveLoop?.recordInteraction(
                note.packageName,
                note.channelId,
                NotificationInteractionType.SNOOZE,
            )
            val record = SnoozeRecord(
                key = key,
                packageName = note.packageName,
                title = note.title,
                text = note.text,
                untilTimestamp = until,
                shadeNotification = note,
            )
            _snoozedRecords.update { current ->
                listOf(record) + current.filter { it.key != key }
            }
        }
        snoozer?.invoke(key, delayMs)
        onNotificationRemoved(key)
    }

    fun unsnooze(key: String) {
        val record = _snoozedRecords.value.find { it.key == key }
        snoozedUntil.remove(key)
        saveSnoozes()
        _snoozedRecords.update { it.filter { r -> r.key != key } }
        if (record?.shadeNotification != null) {
            restoredKeys.add(key)
            _notifications.update { current ->
                sortNotifications(listOf(record.shadeNotification) + current.filter { it.key != key })
            }
        } else {
            refresh()
        }
    }

    /**
     * Brings back cards whose snooze ended a while ago without Android reposting them
     * (the same thing "Wake now" does).
     */
    fun wakeOverdueSnoozes(now: Long = System.currentTimeMillis()) {
        _snoozedRecords.value
            .filter { it.shadeNotification != null && now - it.untilTimestamp > SNOOZE_GRACE_MS }
            .forEach { unsnooze(it.key) }
    }

    private fun isSnoozed(key: String): Boolean {
        val until = snoozedUntil[key] ?: return false
        return if (System.currentTimeMillis() < until) true
        else {
            snoozedUntil.remove(key)
            saveSnoozes()
            _snoozedRecords.update { it.filter { r -> r.key != key } }
            false
        }
    }

    fun undoLastDismiss() {
        val note = _lastDismissed.value ?: return
        _lastDismissed.value = null
        restoredKeys.add(note.key)
        if (unpinnedByDismiss == note.key) {
            unpinnedByDismiss = null
            _pinnedKeys.update { it + note.key }
            store?.savePins(_pinnedKeys.value)
        }
        _dismissedHistory.update { current -> current.filter { it.key != note.key } }
        _notifications.update { current ->
            sortNotifications(listOf(note) + current.filter { it.key != note.key })
        }
    }

    fun clearLastDismissed() {
        _lastDismissed.value = null
    }

    fun refresh() {
        com.supershade.service.NotificationCollector.instance?.refreshNotifications()
    }

    /**
     * Non-dismissable notifications (foreground services, "displaying over other apps") the
     * user swiped away: Android won't let us clear them, so Luma hides them — including their
     * updates — until the app itself removes them.
     */
    private val hiddenUnclearable = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    /** Adds Android's suggested replies (if any) to the app's own, for notifications that can be replied to. */
    private fun ShadeNotification.withSystemSmartReplies(): ShadeNotification {
        if (actions.none { it.replyInput != null }) return this
        val nls = com.supershade.service.NotificationCollector.instance ?: return this
        val suggested = runCatching {
            val ranking = android.service.notification.NotificationListenerService.Ranking()
            if (nls.currentRanking?.getRanking(key, ranking) == true) ranking.smartReplies.map { it.toString() } else emptyList()
        }.getOrDefault(emptyList())
        val merged = (smartReplies + suggested).map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(3)
        return if (merged == smartReplies) this else copy(smartReplies = merged)
    }

    /**
     * Chat notifications titled with only your own name (Discord's "status update"): Android's
     * shade names these from the conversation shortcut the app attaches ("Berry updated their
     * status"), so Luma does the same. Shortcut labels come with the ranking; no extra permission.
     */
    private fun ShadeNotification.withConversationLabel(): ShadeNotification {
        if (!titleIsOwnName || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) return this
        val nls = com.supershade.service.NotificationCollector.instance ?: return this
        val label = runCatching {
            val ranking = android.service.notification.NotificationListenerService.Ranking()
            if (nls.currentRanking?.getRanking(key, ranking) == true) {
                val info = ranking.conversationShortcutInfo
                (info?.longLabel ?: info?.shortLabel)?.toString()?.trim()
            } else null
        }.getOrNull()
        com.supershade.diagnostics.ShadeDiagnostics.event("msg_shortcut",
            "pkg=$packageName found=${!label.isNullOrBlank()} same_as_title=${label.equals(title, ignoreCase = true)}")
        if (label.isNullOrBlank() || label.equals(title, ignoreCase = true)) return this
        return copy(title = label, titleIsOwnName = false)
    }

    /** Android's suggestions often arrive a moment after the notification, in a ranking update. */
    fun onRankingUpdate() {
        _notifications.update { current ->
            var changed = false
            val updated = current.map { n ->
                val m = n.withConversationLabel().withSystemSmartReplies()
                if (m !== n) changed = true
                m
            }
            if (changed) updated else current
        }
    }

    fun onNotificationPosted(sbn: StatusBarNotification) {
        activeSbns[sbn.key] = sbn
        restoredKeys.remove(sbn.key)
        if (sbn.key in hiddenUnclearable) return

        // Apps like Samsung Voice Recorder post an ongoing MediaStyle service notification
        // while also registering a MediaSession. Suppress them from the notification feed;
        // they are routed to the media card.
        if (isMediaOnlyNotification(sbn)) {
            val category = categoryEngine.categorize(sbn, currentClassificationMode, currentAppOverrides, adaptiveLoop)
            val shade = sbn.toShadeNotification(category)
            _voiceRecorderNotification.value = shade
            return
        }

        val category = categoryEngine.categorize(sbn, currentClassificationMode, currentAppOverrides, adaptiveLoop)
        var shade = sbn.toShadeNotification(category).withConversationLabel().withSystemSmartReplies()

        // Notifications with only a custom layout (the Clock app's ringing timer/alarm, many
        // call screens) have no title or text. Keep them when they matter — urgent or with
        // buttons — and give them a readable title; drop only truly empty ones.
        // Some apps (Uber) draw their own layout, which came out as an empty card. Show the
        // words from it as a normal card instead; calls and timers keep their own layout.
        val layout = shade.customView
        if (layout != null && readCustomLayout != null && !shade.isUrgent && shade.chronometerBase == null &&
            shade.nowKind != com.supershade.domain.notification.model.NowKind.CALL &&
            shade.nowKind != com.supershade.domain.notification.model.NowKind.TIMER
        ) {
            val lines = readCustomLayout.invoke(layout)
            shade = shade.copy(
                title = lines.firstOrNull().orEmpty(),
                text = lines.drop(1).joinToString("\n"),
                customView = null,
            )
        }
        if (shade.title.isBlank() && shade.text.isBlank() && !shade.isUrgent && shade.actions.isEmpty() && shade.customView == null) {
            com.supershade.diagnostics.ShadeDiagnostics.event("notif_dropped", "empty")
            return
        }
        if (isSnoozed(shade.key)) return

        // Capture whether this key is genuinely new BEFORE updating the list.
        val isNew = _notifications.value.none { it.key == shade.key }

        _notifications.update { current ->
            // A child arriving after its summary replaces the summary.
            val without = current.filter {
                it.key != shade.key && !(!shade.isGroupSummary && shade.groupKey != null &&
                    it.isGroupSummary && it.packageName == shade.packageName && it.groupKey == shade.groupKey)
            }
            // If this is a group summary and we already have child notifications for
            // this group, omit the summary — children carry all the visible content.
            if (shade.isGroupSummary && without.any {
                    it.packageName == shade.packageName &&
                    it.groupKey == shade.groupKey &&
                    !it.isGroupSummary
                }) {
                without
            } else {
                sortNotifications(listOf(shade) + without)
            }
        }

        // Only show a heads-up peek card for genuinely new, non-summary, non-ongoing notifications.
        // Updates to existing notifications or ongoing services shouldn't spam toasts.
        // Exception: urgent alerts — a timer or alarm going off, an incoming call. These are
        // ongoing and are often an *update* of an existing notification (a running timer turning
        // into "Time's up"), so they pop once per key when they become urgent.
        val urgent = shade.isUrgent
        // Android 16 Live Updates (order tracking, rides, navigation): "promoted ongoing" or a
        // ProgressStyle template. They're ongoing, but pop up once when they first appear.
        val n = sbn.notification
        val template = n.extras.getString(android.app.Notification.EXTRA_TEMPLATE)?.substringAfterLast('$').orEmpty()
        val promoted = (n.flags and 0x00040000) != 0 /* FLAG_PROMOTED_ONGOING */ ||
            template.endsWith("ProgressStyle") || n.extras.containsKey("android.progressSegments")
        com.supershade.diagnostics.ShadeDiagnostics.event("notif_posted",
            "new=$isNew urgent=$urgent ongoing=${shade.isOngoing} promoted=$promoted template=${template.ifBlank { "none" }} " +
                "custom=${shade.customView != null} title=${shade.title.isNotBlank()} text=${shade.text.isNotBlank()} " +
                "actions=${shade.actions.size} summary=${shade.isGroupSummary} channel_hidden=false " +
                // Settings only, no content: why something is or isn't in the Now bar.
                "now=${shade.nowKind?.name ?: "none"} category=${n.category ?: "none"} chrono=${shade.chronometerBase != null} " +
                "silent=${shade.category == com.supershade.domain.notification.model.ShadeCategory.Silent}")
        val isSelf = shade.packageName == com.supershade.BuildConfig.APPLICATION_ID
        if (!isSelf && !shade.isGroupSummary) {
            if (urgent) {
                if (urgentPopped.add(shade.key)) _newNotifications.tryEmit(shade)
            } else {
                urgentPopped.remove(shade.key)
                // Silent notifications never pop up (as on Android), unless they're a Live Update.
                val silent = shade.category == com.supershade.domain.notification.model.ShadeCategory.Silent
                if (isNew && (!shade.isOngoing || promoted) && (!silent || promoted)) _newNotifications.tryEmit(shade)
            }
        }
    }

    /** Keys of urgent alerts (alarm/timer/call) that have already popped up once. */
    private val urgentPopped = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    fun onNotificationRemoved(key: String, reason: Int = 0) {
        activeSbns.remove(key)
        restoredKeys.remove(key)
        // Removed by the app/system (not by our own swipe): forget the local hide.
        if (reason != android.service.notification.NotificationListenerService.REASON_CANCEL) hiddenUnclearable.remove(key)
        urgentPopped.remove(key)
        if (_voiceRecorderNotification.value?.key == key) {
            _voiceRecorderNotification.value = null
        }
        val removed = _notifications.value.find { it.key == key }
        // A card only hidden in Luma (Android won't clear it) is still showing: not history.
        if (removed != null && removed.packageName != com.supershade.BuildConfig.APPLICATION_ID && key !in hiddenUnclearable &&
            // Android's own fixed notices come and go on their own; they were never dismissed.
            !(removed.packageName == "android" && !removed.isClearable)) {
            val record = DismissedNotificationRecord(
                key = removed.key,
                packageName = removed.packageName,
                title = removed.title,
                text = removed.text,
                postTime = removed.postTime,
                dismissedTime = System.currentTimeMillis(),
                category = removed.category,
                isClearable = removed.isClearable,
                channelId = removed.channelId,
                removalReason = reason,
            )
            _dismissedHistory.update { current ->
                (listOf(record) + current.filter { it.key != key }).take(HISTORY_CAP)
            }
        }
        _notifications.update { current -> current.filter { it.key != key } }
        _removedKeys.tryEmit(key)
    }

    /**
     * Drops anything we still show that Android no longer lists. A removal event can be missed
     * (listener reconnecting, process restarts), which left a hung-up call's card on screen.
     * Called with the full active list, so it never removes something that is really there.
     */
    fun reconcile(activeKeys: Set<String>) {
        val kept = activeKeys + restoredKeys
        val gone = _notifications.value.map { it.key }.filter { it !in kept }
        activeSbns.keys.filter { it !in activeKeys }.forEach { activeSbns.remove(it) }
        hiddenUnclearable.removeAll { it !in activeKeys }
        if (_voiceRecorderNotification.value?.let { it.key !in activeKeys } == true) _voiceRecorderNotification.value = null
        if (gone.isEmpty()) return
        com.supershade.diagnostics.ShadeDiagnostics.event("notif_reconciled", "removed=${gone.size}")
        gone.forEach { urgentPopped.remove(it) }
        _notifications.update { current -> current.filter { it.key in kept } }
        gone.forEach { _removedKeys.tryEmit(it) }
    }

    fun cancelAndRemove(key: String) {
        val target = _notifications.value.find { it.key == key }
        if (target != null) {
            if (target.isClearable) {
                _lastDismissed.value = target
                val elapsed = System.currentTimeMillis() - target.postTime
                val isFast = elapsed in 0..4000L
                adaptiveLoop?.recordInteraction(
                    target.packageName,
                    target.channelId,
                    if (isFast) NotificationInteractionType.FAST_DISMISS else NotificationInteractionType.DISMISS,
                )
            } else {
                // Can't be cleared: hide it in Luma (and don't count it towards auto-quieting).
                hiddenUnclearable.add(key)
                onNotificationRemoved(key, android.service.notification.NotificationListenerService.REASON_CANCEL)
                return
            }
        }
        val cancel = canceller
        if (cancel == null) {
            android.util.Log.w("Luma Shade/Repo", "Dismiss of $key while the notification listener is disconnected")
        }
        cancel?.invoke(key)
        unpinDismissed(key)
        val group = groupOf(key)
        onNotificationRemoved(key, android.service.notification.NotificationListenerService.REASON_CANCEL)
        cancelOrphanSummaries(setOfNotNull(group))
    }

    /** After a tap opened it: clear it if the app asked for that, as Android's own shade does. */
    fun onOpened(note: ShadeNotification) {
        if (!note.autoCancel || !note.isClearable) return
        canceller?.invoke(note.key)
        unpinDismissed(note.key)
        val group = groupOf(note.key)
        onNotificationRemoved(note.key, android.service.notification.NotificationListenerService.REASON_CLICK)
        cancelOrphanSummaries(setOfNotNull(group))
    }

    private fun groupOf(key: String): String? = activeSbns[key]?.takeIf { it.notification.group != null }?.groupKey

    /** A group summary left without children would come back as its own card on the next refresh. */
    private fun cancelOrphanSummaries(groups: Set<String>) {
        if (groups.isEmpty()) return
        val members = activeSbns.values.filter { it.notification.group != null }.map {
            GroupMember(
                key = it.key,
                group = it.groupKey,
                isSummary = it.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY != 0,
                isClearable = it.isClearable,
            )
        }
        orphanSummaryKeys(groups, members).forEach { key ->
            canceller?.invoke(key)
            onNotificationRemoved(key, android.service.notification.NotificationListenerService.REASON_CANCEL)
        }
    }

    fun cancelAll() {
        val now = System.currentTimeMillis()
        val pinned = _pinnedKeys.value
        // Pinned and ongoing notifications are immune to Clear all
        val dismissible = _notifications.value.filter { it.isClearable && it.key !in pinned }
        val newRecords = dismissible.map { note ->
            DismissedNotificationRecord(
                key = note.key,
                packageName = note.packageName,
                title = note.title,
                text = note.text,
                postTime = note.postTime,
                dismissedTime = now,
                category = note.category,
                isClearable = note.isClearable,
                channelId = note.channelId,
            )
        }
        _dismissedHistory.update { current ->
            (newRecords + current).distinctBy { it.key }.take(HISTORY_CAP)
        }
        dismissible.forEach { note ->
            adaptiveLoop?.recordInteraction(note.packageName, note.channelId, NotificationInteractionType.CLEAR_ALL)
        }
        // Only these keys: cancelAllNotifications() would also take the pinned ones.
        val keys = dismissible.map { it.key }
        val groups = keys.mapNotNull { groupOf(it) }.toSet()
        if (keys.isNotEmpty()) clearAller?.invoke(keys)
        keys.forEach { activeSbns.remove(it); restoredKeys.remove(it); _removedKeys.tryEmit(it) }
        _notifications.update { current -> current.filter { !it.isClearable || it.key in pinned } }
        cancelOrphanSummaries(groups)
    }

    fun recordLaunch(note: ShadeNotification) {
        adaptiveLoop?.recordInteraction(
            note.packageName,
            note.channelId,
            NotificationInteractionType.CLICK,
        )
    }

    fun recordReply(note: ShadeNotification) {
        adaptiveLoop?.recordInteraction(
            note.packageName,
            note.channelId,
            NotificationInteractionType.REPLY,
        )
    }

    fun clearAll() {
        val pinned = _pinnedKeys.value
        _notifications.update { current -> current.filter { it.key in pinned } }
    }

    /** Adds history read back from disk (newest first, no duplicates, live entries win). */
    fun restoreHistory(saved: List<DismissedNotificationRecord>) {
        if (saved.isEmpty()) return
        _dismissedHistory.update { current ->
            (current + saved).distinctBy { it.key }.sortedByDescending { it.dismissedTime }.take(HISTORY_CAP)
        }
    }

    fun clearDismissedHistory() {
        _dismissedHistory.value = emptyList()
    }
}
