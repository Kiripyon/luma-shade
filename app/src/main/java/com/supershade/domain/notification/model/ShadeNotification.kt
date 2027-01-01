package com.supershade.domain.notification.model

import android.app.Notification
import android.app.RemoteInput
import android.graphics.drawable.Icon
import android.service.notification.StatusBarNotification

data class ShadeNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val subText: String?,
    val category: ShadeCategory,
    val smallIcon: Icon?,
    val largeIcon: Icon? = null,
    val isGroupSummary: Boolean,
    val groupKey: String?,
    val postTime: Long,
    val actions: List<NotificationAction>,
    val isClearable: Boolean,
    /** The app asked for it to go away once opened (FLAG_AUTO_CANCEL). */
    val autoCancel: Boolean = false,
    val contentIntent: android.app.PendingIntent? = null,
    val isConversation: Boolean = false,
    val conversationTitle: String? = null,
    val progress: Int = 0,
    val progressMax: Int = 0,
    val isProgressIndeterminate: Boolean = false,
    val picture: android.graphics.Bitmap? = null,
    val channelId: String? = null,
    val isOngoing: Boolean = false,
    val otpCode: String? = null,
    val isVipAlert: Boolean = false,
    /** Timer/alarm going off, incoming call or full-screen alert: pops up and stays until acted on. */
    val isUrgent: Boolean = false,
    /** The app's own layout, shown when it gives no title/text (custom-view notifications). */
    val customView: android.widget.RemoteViews? = null,
    /** A call that has been answered or placed, as opposed to one that is ringing. */
    val isOngoingCall: Boolean = false,
    /** The longer text apps provide for the expanded view (BigTextStyle / InboxStyle). */
    val bigText: String = "",
    /** A media player's notification (MediaStyle / media session) — shown as the player card. */
    val isMediaStyle: Boolean = false,
    /**
     * One-tap replies: the app's own suggestions (RemoteInput choices) plus Android's suggested
     * replies for the notification (NotificationListenerService.Ranking). Empty when the
     * notification has no reply action.
     */
    val smartReplies: List<String> = emptyList(),
    /** What kind of live item this is for the Now bar (null = an ordinary notification). */
    val nowKind: NowKind? = null,
    /** Moved to Silent by the user's per-app rule (wins over the Conversations section). */
    val userSilenced: Boolean = false,
    /**
     * Chat notification whose title is only your own name with no other sender (Discord status
     * updates). The repository then uses the conversation shortcut's label, as Android does.
     */
    val titleIsOwnName: Boolean = false,
    /** Chronometer base (epoch ms) when the app shows a running clock (timers, calls, stopwatches). */
    val chronometerBase: Long? = null,
    val chronometerCountDown: Boolean = false,
)

/** Live, ongoing things that get a pill in the Now bar. */
enum class NowKind { CALL, TIMER, NAVIGATION, PROGRESS, RECORDING, LIVE }

data class NotificationAction(
    val label: String,
    val pendingIntent: android.app.PendingIntent?,
    val replyInput: android.app.RemoteInput? = null,
)

fun StatusBarNotification.toShadeNotification(category: ShadeCategory): ShadeNotification {
    val extras = notification.extras
    val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
        ?: notification.tickerText?.toString()
        ?: ""

    val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        ?: extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n")
        ?: extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()
        ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        ?: ""

    val rawSubText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        ?: extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()

    val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
    val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
    // Android 16 Live Updates (ProgressStyle: delivery / rideshare) have no EXTRA_PROGRESS_MAX;
    // the bar's length is the sum of its segments (100 when none are given).
    val progressSegments = runCatching {
        @Suppress("DEPRECATION")
        (extras.get("android.progressSegments") as? java.util.ArrayList<*>)?.filterIsInstance<android.os.Bundle>()
    }.getOrNull()
    val isProgressStyle = progressSegments != null || extras.containsKey("android.progressPoints") ||
        extras.getString(Notification.EXTRA_TEMPLATE)?.endsWith("ProgressStyle") == true
    val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0).takeIf { it > 0 }
        ?: if (isProgressStyle) (progressSegments?.sumOf { it.getInt("length", 0) }?.takeIf { it > 0 } ?: 100) else 0
    val isProgressIndeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)

    // BigPictureStyle image — scale down to cap memory at ~512px wide
    val rawPicture = (extras.get(Notification.EXTRA_PICTURE) as? android.graphics.Bitmap)
        ?: (extras.get(Notification.EXTRA_PICTURE_ICON) as? android.graphics.Bitmap)
    val picture = rawPicture?.let { bmp ->
        val maxW = 512
        if (bmp.width > maxW) {
            val scale = maxW.toFloat() / bmp.width
            android.graphics.Bitmap.createScaledBitmap(
                bmp, maxW, (bmp.height * scale).toInt(), true
            )
        } else bmp
    }

    val isMessaging = notification.category == Notification.CATEGORY_MESSAGE ||
        extras.containsKey(Notification.EXTRA_MESSAGING_PERSON) ||
        extras.containsKey(Notification.EXTRA_MESSAGES) ||
        !conversationTitle.isNullOrBlank()

    // Chat-style notifications: the newest message's sender. Some apps (Discord status updates)
    // put *your* name in the title and the friend's name only on the message, so when the title is
    // empty or just your own name, show the sender (and their photo) instead.
    val selfName = runCatching {
        @Suppress("DEPRECATION")
        (extras.getParcelable(Notification.EXTRA_MESSAGING_PERSON) as? android.app.Person)?.name?.toString()
    }.getOrNull() ?: extras.getCharSequence("android.selfDisplayName")?.toString()
    val lastMessage = runCatching {
        @Suppress("DEPRECATION")
        extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.filterIsInstance<android.os.Bundle>()?.lastOrNull()
    }.getOrNull()
    val lastSenderPerson = runCatching {
        @Suppress("DEPRECATION")
        lastMessage?.getParcelable("sender_person") as? android.app.Person
    }.getOrNull()
    val lastSender = (lastSenderPerson?.name ?: lastMessage?.getCharSequence("sender"))?.toString()?.trim()
    val selfTrim = selfName?.trim().orEmpty()
    fun isSelf(name: String?) = !name.isNullOrBlank() && selfTrim.isNotEmpty() && name.trim().equals(selfTrim, ignoreCase = true)
    val titleIsSelf = rawTitle.isBlank() || isSelf(rawTitle)
    val peopleNames = runCatching {
        @Suppress("DEPRECATION")
        (extras.getParcelableArrayList<android.os.Parcelable>(Notification.EXTRA_PEOPLE_LIST))
            ?.filterIsInstance<android.app.Person>()?.mapNotNull { it.name?.toString()?.trim() }
    }.getOrNull().orEmpty()
    val conv = conversationTitle?.trim()
    fun differs(name: String?) = !name.isNullOrBlank() && !isSelf(name) && !name.trim().equals(rawTitle.trim(), ignoreCase = true)
    // Who the notification is really from, when the title is just your own name: the newest
    // message's sender, else the conversation's title, else the first person attached.
    val friend = when {
        !isMessaging || !titleIsSelf -> null
        differs(lastSender) -> lastSender
        differs(conv) -> conv
        else -> peopleNames.firstOrNull { differs(it) }
    }
    val senderTitle = friend?.let { f ->
        if (f == lastSender && differs(conv) && !conv.equals(f, ignoreCase = true)) "$conv: $f" else f
    }
    if (isMessaging) {
        // No names or text, only how fields relate, to check sender fixes from a report.
        fun rel(name: String?) = when {
            name.isNullOrBlank() -> "none"
            isSelf(name) -> "self"
            name.trim().equals(rawTitle.trim(), ignoreCase = true) -> "title"
            else -> "other"
        }
        com.supershade.diagnostics.ShadeDiagnostics.event("msg_title",
            "pkg=$packageName template=${extras.getString(Notification.EXTRA_TEMPLATE)?.substringAfterLast('$')} " +
                "has_self=${selfTrim.isNotEmpty()} title=${rel(rawTitle)} sender=${rel(lastSender)} conv=${rel(conv)} " +
                "people=${peopleNames.map { rel(it) }} sub=${rel(rawSubText)} big_title=${rel(extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString())} " +
                "used=${senderTitle != null}")
    }
    val messageText = if (rawText.isBlank()) lastMessage?.getCharSequence("text")?.toString().orEmpty() else rawText

    @Suppress("DEPRECATION")
    val customLayout = if (rawTitle.isBlank() && rawText.isBlank())
        (notification.contentView ?: notification.bigContentView) else null
    // Custom-layout alerts (Clock's "Time's up", alarms, calls) carry no title/text.
    val fallbackTitle = when {
        rawTitle.isNotBlank() || rawText.isNotBlank() -> ""
        notification.category == Notification.CATEGORY_CALL -> "Incoming call"
        notification.category == Notification.CATEGORY_ALARM -> "Ringing"
        notification.category == "stopwatch" -> "Stopwatch"
        else -> ""
    }
    val metric = metricClock(extras)
    return ShadeNotification(
        key = key,
        packageName = packageName,
        title = senderTitle ?: com.supershade.util.cleanNotificationText(rawTitle).trim().ifBlank { fallbackTitle },
        titleIsOwnName = isMessaging && titleIsSelf && senderTitle == null && rawTitle.isNotBlank(),
        text = com.supershade.util.cleanNotificationText(messageText),
        subText = rawSubText?.trim(),
        category = category,
        smallIcon = notification.smallIcon,
        largeIcon = notification.getLargeIcon() ?: if (senderTitle != null && friend == lastSender) lastSenderPerson?.icon else null,
        isGroupSummary = notification.flags and Notification.FLAG_GROUP_SUMMARY != 0,
        groupKey = notification.group,
        postTime = postTime,
        actions = notification.actions?.mapNotNull { action ->
            val title = action.title?.toString()?.trim()
            if (!title.isNullOrBlank()) NotificationAction(
                label = title,
                pendingIntent = action.actionIntent,
                replyInput = action.remoteInputs?.firstOrNull(),
            ) else null
        } ?: emptyList(),
        isClearable = isClearable,
        autoCancel = notification.flags and Notification.FLAG_AUTO_CANCEL != 0,
        smartReplies = notification.actions
            ?.firstOrNull { a -> a.remoteInputs?.any { it.allowFreeFormInput || !it.choices.isNullOrEmpty() } == true }
            ?.remoteInputs?.firstOrNull()?.choices?.map { it.toString() }?.filter { it.isNotBlank() }
            ?: emptyList(),
        contentIntent = notification.contentIntent,
        isConversation = isMessaging,
        conversationTitle = conversationTitle?.trim(),
        progress = progress,
        progressMax = progressMax,
        isProgressIndeterminate = isProgressIndeterminate,
        picture = picture,
        channelId = notification.channelId,
        isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT != 0) || !isClearable,
        otpCode = com.supershade.domain.notification.OtpDetector.extractOtp(rawTitle, rawText, rawSubText),
        isVipAlert = com.supershade.domain.notification.OtpDetector.isVipAlert(rawTitle, rawText, rawSubText),
        customView = customLayout,
        isOngoingCall = notification.category == Notification.CATEGORY_CALL &&
            (extras.getInt("android.callType", 0) == 2 ||
                (notification.fullScreenIntent == null && extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))),
        isMediaStyle = extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            extras.getString(Notification.EXTRA_TEMPLATE)?.endsWith("MediaStyle") == true,
        bigText = com.supershade.util.cleanNotificationText(extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n")
            ?: "").trim(),
        nowKind = nowKindOf(packageName, notification, extras, progressMax, isProgressStyle),
        chronometerBase = metric?.base
            ?: if (extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) && notification.`when` > 0) notification.`when` else null,
        chronometerCountDown = metric?.countDown ?: extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN),
        isUrgent = notification.fullScreenIntent != null ||
            notification.category == Notification.CATEGORY_CALL ||
            (notification.category == Notification.CATEGORY_ALARM &&
                (notification.flags and Notification.FLAG_INSISTENT) != 0),
    )
}

/**
 * Only ongoing (non-dismissable) items that are happening right now qualify, never media players
 * (they have their own card) or quiet background services.
 */
private val CLOCK_APPS = setOf(
    "com.google.android.deskclock", "com.android.deskclock", "com.sec.android.app.clockpackage",
    "com.oneplus.deskclock", "com.coloros.alarmclock", "com.android.BBKClock", "com.miui.clock",
)

private fun nowKindOf(pkg: String, n: Notification, extras: android.os.Bundle, progressMax: Int, isProgressStyle: Boolean): NowKind? {
    val ongoing = n.flags and Notification.FLAG_ONGOING_EVENT != 0
    val promoted = n.flags and 0x00040000 != 0 // FLAG_PROMOTED_ONGOING (Android 16 Live Updates)
    if (!ongoing && !promoted) return null
    if (extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return null
    val chrono = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER)
    return when {
        n.category == Notification.CATEGORY_CALL -> NowKind.CALL
        // Clock apps' running timers and stopwatches, however the app labels them.
        pkg in CLOCK_APPS && (chrono || n.category == Notification.CATEGORY_ALARM ||
            n.channelId?.contains("timer", true) == true || n.channelId?.contains("stopwatch", true) == true) -> NowKind.TIMER
        n.category == Notification.CATEGORY_NAVIGATION -> NowKind.NAVIGATION
        n.category == Notification.CATEGORY_ALARM || n.category == "stopwatch" ||
            n.channelId?.contains("timer", true) == true -> NowKind.TIMER
        n.channelId == "luma_screen_record" -> NowKind.RECORDING
        isProgressStyle || (progressMax > 0 && n.category == Notification.CATEGORY_PROGRESS) -> NowKind.PROGRESS
        promoted -> NowKind.LIVE
        chrono && n.category != Notification.CATEGORY_SERVICE -> NowKind.TIMER
        else -> null
    }
}
