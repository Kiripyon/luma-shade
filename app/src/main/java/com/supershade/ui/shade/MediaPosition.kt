package com.supershade.ui.shade

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.supershade.domain.media.MediaState
import kotlinx.coroutines.delay

/**
 * Playback position that advances locally once a second while playing and while the shade
 * is visible. Keeping the tick inside the media card means only the scrubber recomposes,
 * instead of the whole shade state changing every second.
 */
@Composable
fun rememberLivePosition(media: MediaState): Long {
    var position by remember(media.position, media.isPlaying, media.duration) {
        mutableLongStateOf(media.position)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(media.position, media.isPlaying, media.duration, lifecycle) {
        if (!media.isPlaying || media.duration <= 0L) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(1000L)
                position = (position + 1000L).coerceAtMost(media.duration)
            }
        }
    }
    return position
}
