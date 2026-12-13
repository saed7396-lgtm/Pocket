package com.mikazuki.pocketfamiliar.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicPlaybackDebouncerTest {
    @Test fun playbackStartRequiresStableSignal() {
        val detector = MusicPlaybackDebouncer(startConfirmMs = 500L)
        assertNull(detector.update(true, 100L))
        assertNull(detector.update(true, 400L))
        assertEquals(true, detector.update(true, 600L))
    }

    @Test fun briefStartNoiseDoesNotActivateMusicMode() {
        val detector = MusicPlaybackDebouncer(startConfirmMs = 500L)
        assertNull(detector.update(true, 100L))
        assertNull(detector.update(false, 250L))
        assertNull(detector.update(true, 300L))
        assertNull(detector.update(false, 450L))
        assertEquals(false, detector.isPlaying)
    }

    @Test fun stopRequiresLongerStableSignalThanStart() {
        val detector = MusicPlaybackDebouncer(startConfirmMs = 0L, stopConfirmMs = 1_500L)
        assertNull(detector.update(true, 100L))
        assertEquals(true, detector.update(true, 101L))
        assertNull(detector.update(false, 200L))
        assertNull(detector.update(false, 1_699L))
        assertEquals(false, detector.update(false, 1_700L))
    }

    @Test fun signalReturningBeforeStopWindowCancelsStop() {
        val detector = MusicPlaybackDebouncer(startConfirmMs = 0L, stopConfirmMs = 1_500L)
        assertNull(detector.update(true, 0L))
        assertEquals(true, detector.update(true, 1L))
        assertNull(detector.update(false, 100L))
        assertNull(detector.update(true, 800L))
        assertEquals(true, detector.isPlaying)
    }
}
