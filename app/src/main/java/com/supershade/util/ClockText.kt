package com.supershade.util

/** "4:05" / "1:02:09" for a running timer or stopwatch; a finished countdown shows "-0:07". */
fun clockText(base: Long, countDown: Boolean, now: Long): String {
    val ms = if (countDown) base - now else now - base
    val s = (kotlin.math.abs(ms) / 1000).toInt()
    val text = if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    return if (ms < 0 && countDown) "-$text" else text
}
