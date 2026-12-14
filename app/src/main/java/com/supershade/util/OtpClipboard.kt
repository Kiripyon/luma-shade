package com.supershade.util

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle

/** Copies a one-time code, marked sensitive so keyboards and clipboard previews hide it. */
object OtpClipboard {
    fun copy(context: Context, code: String): Boolean = runCatching {
        val clip = ClipData.newPlainText("One-time code", code)
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
    }.isSuccess
}
