package com.supershade.ui.shade

import android.content.Context
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Process-wide cache of app labels and small launcher icons for notification cards.
 * Labels and icons were previously looked up per card on every composition (labels on
 * the main thread); with the shade kept composed this keeps scrolling and re-entry free
 * of package-manager calls and bitmap decodes.
 */
object AppInfoCache {
    private val labels = LruCache<String, String>(128)
    private val icons = object : LruCache<String, ImageBitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    /** Notification large icons (avatars), keyed by notification key + post time. */
    private val largeIcons = object : LruCache<String, ImageBitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }

    fun cachedLargeIcon(key: String): ImageBitmap? = largeIcons.get(key)

    fun largeIcon(context: Context, key: String, icon: android.graphics.drawable.Icon, sizePx: Int): ImageBitmap? {
        largeIcons.get(key)?.let { return it }
        val bmp = try {
            icon.loadDrawable(context)?.toBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)?.asImageBitmap()
        } catch (_: Exception) { null }
        if (bmp != null) largeIcons.put(key, bmp)
        return bmp
    }

    fun cachedLabel(packageName: String): String? = labels.get(packageName)
    fun cachedIcon(packageName: String, sizePx: Int): ImageBitmap? = icons.get("$packageName@$sizePx")

    fun label(context: Context, packageName: String): String {
        labels.get(packageName)?.let { return it }
        val label = try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
        labels.put(packageName, label)
        return label
    }

    fun icon(context: Context, packageName: String, sizePx: Int): ImageBitmap? {
        val key = "$packageName@$sizePx"
        icons.get(key)?.let { return it }
        val bmp = try {
            context.packageManager.getApplicationIcon(packageName)
                .toBitmap(sizePx, sizePx, android.graphics.Bitmap.Config.ARGB_8888)
                .asImageBitmap()
        } catch (_: Exception) { null }
        if (bmp != null) icons.put(key, bmp)
        return bmp
    }
}

/** App label, resolved off the main thread on first use and cached afterwards. */
@Composable
fun rememberAppLabel(packageName: String): String {
    val context = LocalContext.current
    val fallback = remember(packageName) {
        AppInfoCache.cachedLabel(packageName)
            ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
    val label by produceState(fallback, packageName) {
        // Always assign: produceState keeps its previous value when the key changes (e.g.
        // a lazy-list row reused for another app), so a cache hit must still be written.
        value = AppInfoCache.cachedLabel(packageName)
            ?: withContext(Dispatchers.IO) { AppInfoCache.label(context.applicationContext, packageName) }
    }
    return label
}

/** Launcher icon bitmap, decoded once per package and size. */
@Composable
fun rememberAppIcon(packageName: String, sizePx: Int = 48): ImageBitmap? {
    val context = LocalContext.current
    val icon by produceState(AppInfoCache.cachedIcon(packageName, sizePx), packageName, sizePx) {
        value = AppInfoCache.cachedIcon(packageName, sizePx)
            ?: withContext(Dispatchers.IO) { AppInfoCache.icon(context.applicationContext, packageName, sizePx) }
    }
    return icon
}

/** Notification large icon, decoded once per notification revision. */
@Composable
fun rememberLargeIcon(notificationKey: String, postTime: Long, icon: android.graphics.drawable.Icon?, sizePx: Int = 96): ImageBitmap? {
    val context = LocalContext.current
    val cacheKey = "$notificationKey@$postTime@$sizePx"
    val bitmap by produceState(AppInfoCache.cachedLargeIcon(cacheKey), cacheKey, icon) {
        value = if (icon == null) null else AppInfoCache.cachedLargeIcon(cacheKey)
            ?: withContext(Dispatchers.IO) { AppInfoCache.largeIcon(context.applicationContext, cacheKey, icon, sizePx) }
    }
    return bitmap
}
