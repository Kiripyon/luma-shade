package com.supershade.domain.rules

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** A named snapshot of Luma's look and layout. [data] is the captured settings as JSON. */
@Serializable
data class LayoutPreset(val name: String, val data: String)

/** Rules for the list of saved presets. Pure, so it can be unit-tested. */
object LayoutPresets {
    const val MAX_PRESETS = 10
    const val MAX_NAME = 24

    private val json = Json { ignoreUnknownKeys = true }

    fun cleanName(raw: String): String = raw.trim().take(MAX_NAME)

    /** Replaces a preset with the same name (ignoring case); adds a new one unless the list is full. */
    fun upsert(list: List<LayoutPreset>, preset: LayoutPreset): List<LayoutPreset> {
        val name = cleanName(preset.name)
        if (name.isEmpty()) return list
        val fixed = preset.copy(name = name)
        val i = list.indexOfFirst { it.name.equals(name, ignoreCase = true) }
        return when {
            i >= 0 -> list.toMutableList().also { it[i] = fixed }
            list.size >= MAX_PRESETS -> list
            else -> list + fixed
        }
    }

    fun remove(list: List<LayoutPreset>, name: String): List<LayoutPreset> =
        list.filterNot { it.name.equals(name, ignoreCase = true) }

    fun encode(list: List<LayoutPreset>): String = json.encodeToString(list)

    fun decode(raw: String?): List<LayoutPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<LayoutPreset>>(raw)
                .filter { cleanName(it.name).isNotEmpty() }
                .map { it.copy(name = cleanName(it.name)) }
                .distinctBy { it.name.lowercase() }
                .take(MAX_PRESETS)
        }.getOrDefault(emptyList())
    }
}
