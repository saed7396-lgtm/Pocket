package com.mikazuki.pocketfamiliar.util

/** Stable playback transitions based on elapsed realtime. */
class MusicPlaybackDebouncer(
    private val startConfirmMs: Long = 500L,
    private val stopConfirmMs: Long = 1_500L,
) {
    var isPlaying: Boolean = false
        private set
    private var candidate: Boolean? = null
    private var candidateSinceMs: Long = 0L

    fun update(signalPlaying: Boolean, nowMs: Long): Boolean? {
        if (signalPlaying == isPlaying) {
            candidate = null
            return null
        }
        if (candidate != signalPlaying) {
            candidate = signalPlaying
            candidateSinceMs = nowMs
            return null
        }
        val requiredDuration = if (signalPlaying) startConfirmMs else stopConfirmMs
        if (nowMs - candidateSinceMs < requiredDuration) return null
        isPlaying = signalPlaying
        candidate = null
        return isPlaying
    }
}
