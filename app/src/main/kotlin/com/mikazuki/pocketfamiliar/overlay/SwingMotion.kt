package com.mikazuki.pocketfamiliar.overlay

import android.os.SystemClock
import kotlin.math.sin

/** Shared swing phase so the familiar and its seat move as one object. */
internal object SwingMotion {
    fun angleDegrees(): Float =
        sin(SystemClock.uptimeMillis() / 1000f * 2.8f) * 9f
}
