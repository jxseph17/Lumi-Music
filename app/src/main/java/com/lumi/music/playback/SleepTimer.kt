package com.lumi.music.playback

import kotlinx.coroutines.flow.MutableStateFlow

/** Sleep timer state shared by the playback service (owner) and the UI. */
object SleepTimer {
    val remainingMs = MutableStateFlow(0L)
    val selectedMinutes = MutableStateFlow(0)

    fun reset() {
        remainingMs.value = 0L
        selectedMinutes.value = 0
    }
}
