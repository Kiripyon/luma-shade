package com.supershade.domain.notification

import com.supershade.domain.notification.model.ShadeCategory
import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** A dismissed notification as written to disk. Plain fields so the file is easy to read and test. */
@Serializable
data class StoredDismissal(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val dismissedTime: Long,
    val category: String = "All",
    val isClearable: Boolean = true,
    val channelId: String? = null,
    val removalReason: Int = 0,
)

/**
 * What is allowed onto disk, and how it is written. Pure, so it can be unit-tested.
 *
 * The history holds notification text, so it is opt-in, kept only for the chosen number of days,
 * capped in size, and never contains a notification that carries a one-time code.
 */
object DismissedHistoryCodec {
    const val MAX_RECORDS = 200
    const val MIN_DAYS = 1
    const val MAX_DAYS = 30
    val RETENTION_OPTIONS = listOf(1, 3, 7)

    private val json = Json { ignoreUnknownKeys = true }

    /** Newest first, one entry per key, nothing older than [retentionDays], no one-time codes. */
    fun select(records: List<StoredDismissal>, retentionDays: Int, now: Long): List<StoredDismissal> {
        val cutoff = now - retentionDays.coerceIn(MIN_DAYS, MAX_DAYS) * 86_400_000L
        return records.asSequence()
            .filter { it.dismissedTime >= cutoff }
            .filter { OtpDetector.extractOtp(it.title, it.text) == null }
            .sortedByDescending { it.dismissedTime }
            .distinctBy { it.key }
            .take(MAX_RECORDS)
            .toList()
    }

    fun encode(records: List<StoredDismissal>): String = json.encodeToString(records)

    fun decode(raw: String?): List<StoredDismissal> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<StoredDismissal>>(raw) }.getOrDefault(emptyList())
    }
}

/**
 * Optional on-device copy of the dismissed list, in the app's private storage. Excluded from
 * backups (see the backup rules) and never part of diagnostics or the settings export.
 */
class DismissedHistoryStore(private val file: File) {

    fun load(retentionDays: Int, now: Long = System.currentTimeMillis()): List<DismissedNotificationRecord> {
        if (!file.exists()) return emptyList()
        val raw = runCatching { file.readText() }.getOrNull()
        return DismissedHistoryCodec.select(DismissedHistoryCodec.decode(raw), retentionDays, now).map { it.toRecord() }
    }

    fun save(records: List<DismissedNotificationRecord>, retentionDays: Int, now: Long = System.currentTimeMillis()) {
        val kept = DismissedHistoryCodec.select(records.map { it.toStored() }, retentionDays, now)
        if (kept.isEmpty()) {
            delete()
            return
        }
        runCatching {
            val tmp = tmpFile()
            tmp.writeText(DismissedHistoryCodec.encode(kept))
            if (!tmp.renameTo(file)) {
                file.delete()
                tmp.renameTo(file)
            }
        }
    }

    fun delete() {
        runCatching { file.delete() }
        runCatching { tmpFile().delete() }
    }

    private fun tmpFile() = File(file.parentFile, file.name + ".tmp")

    private fun DismissedNotificationRecord.toStored() = StoredDismissal(
        key = key, packageName = packageName, title = title, text = text, postTime = postTime,
        dismissedTime = dismissedTime, category = category.name, isClearable = isClearable,
        channelId = channelId, removalReason = removalReason,
    )

    private fun StoredDismissal.toRecord() = DismissedNotificationRecord(
        key = key, packageName = packageName, title = title, text = text, postTime = postTime,
        dismissedTime = dismissedTime,
        category = ShadeCategory.entries.firstOrNull { it.name == category } ?: ShadeCategory.All,
        isClearable = isClearable, channelId = channelId, removalReason = removalReason,
    )
}
