package com.mikazuki.pocketfamiliar.overlay

import android.os.SystemClock
import kotlin.math.sin

/** Character-specific geometry and timing for authored swing animations. */
internal object SwingMotion {
    data class Profile(
        val amplitudeDegrees: Float,
        val frequencyRadiansPerSecond: Float,
        val widthDp: Int,
        val heightDp: Int,
        val seatRatio: Float,
    )
    fun profileFor(characterId: String): Profile? = when (characterId.lowercase()) {
        "abby" -> Profile(6.5f, 2.15f, 112, 88, 0.70f)
        "forest_fairy" -> Profile(8f, 1.8f, 120, 92, 0.68f)
        "sonic" -> Profile(5.5f, 2.6f, 116, 88, 0.69f)
        else -> null
    }
    /** Both the seat and character read this exact phase during the same frame. */
    fun angleDegrees(profile: Profile): Float =
        sin(SystemClock.uptimeMillis() / 1000f * profile.frequencyRadiansPerSecond) * profile.amplitudeDegrees
    fun characterVerticalOffsetPx(characterHeightPx: Int, density: Float, profile: Profile): Float {
        val scale = characterHeightPx / (64f * density).coerceAtLeast(1f)
        val seatY = profile.heightDp * density * scale * profile.seatRatio
        return seatY - characterHeightPx * 0.5f
    }
}