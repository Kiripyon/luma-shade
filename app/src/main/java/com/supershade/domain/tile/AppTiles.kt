package com.supershade.domain.tile

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.quicksettings.TileService

/**
 * Quick Settings tiles that other installed apps provide (smart home, VPN, timers, garage doors…),
 * found the same way Android's own Quick Settings finds them. Luma stores them as
 * `custom(package/class)`, the same token Android uses.
 */
object AppTiles {
    data class AppTile(val id: String, val component: String, val label: String, val appLabel: String)

    fun installed(context: Context): List<AppTile> {
        val pm = context.packageManager
        val services = runCatching { pm.queryIntentServices(Intent(TileService.ACTION_QS_TILE), 0) }.getOrDefault(emptyList())
        return services.mapNotNull { ri ->
            val si = ri.serviceInfo ?: return@mapNotNull null
            if (si.packageName == context.packageName || si.packageName == "com.android.systemui") return@mapNotNull null
            if (!si.exported) return@mapNotNull null
            val component = ComponentName(si.packageName, si.name).flattenToShortString()
            val label = runCatching { si.loadLabel(pm).toString() }.getOrDefault(si.name.substringAfterLast('.'))
            val app = runCatching { si.applicationInfo.loadLabel(pm).toString() }.getOrDefault(si.packageName)
            AppTile("custom($component)", component, label, app)
        }.sortedWith(compareBy({ it.appLabel.lowercase() }, { it.label.lowercase() }))
    }

    fun componentOf(id: String): String? =
        if (id.startsWith("custom(") && id.endsWith(")")) id.substring(7, id.length - 1).trim() else null
}
