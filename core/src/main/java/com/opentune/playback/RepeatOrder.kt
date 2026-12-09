package com.opentune.playback

import androidx.media3.common.Player

/**
 * What both repeat buttons move through — the app's own, and the one in the notification and
 * Android Auto: off, then the whole queue, then the song playing, then off again. One order,
 * so the two never drift apart.
 */
object RepeatOrder {
    /** The mode after [mode] (a `Player.REPEAT_MODE_` value). */
    fun next(mode: Int): Int = when (mode) {
        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
        else -> Player.REPEAT_MODE_OFF
    }
}
