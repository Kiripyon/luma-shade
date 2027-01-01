package com.supershade.domain.notification

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView

/** The visible words in a notification that draws its own layout. Empty if it can't be built. */
fun readCustomLayoutText(context: Context, views: RemoteViews): List<String> = runCatching {
    val lines = mutableListOf<String>()
    fun walk(view: View) {
        if (view.visibility != View.VISIBLE) return
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) walk(view.getChildAt(i))
        } else if (view is TextView && view !is Button) {
            view.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { lines += it }
        }
    }
    walk(views.apply(context, FrameLayout(context)))
    lines.distinct()
}.getOrDefault(emptyList())
