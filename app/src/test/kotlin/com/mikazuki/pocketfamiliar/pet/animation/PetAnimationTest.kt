package com.mikazuki.pocketfamiliar.pet.animation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PetAnimationTest {

    @Test
    fun stripFramesUseOneHorizontalRowAndStableFrameIndices() {
        val frames = stripFrames(123, 4)

        assertEquals(4, frames.size)
        frames.forEachIndexed { index, frame ->
            assertTrue(frame is PetFrame.Atlas)
            frame as PetFrame.Atlas
            assertEquals(123, frame.resId)
            assertEquals(index, frame.frameIndex)
            assertEquals(4, frame.columns)
            assertEquals(1, frame.rows)
        }
    }

    @Test
    fun threeFrameReactionStripKeepsItsOwnGrid() {
        val animation = PetAnimation(
            frames = stripFrames(456, 3),
            frameDurationMs = 180,
            loop = false,
        )

        assertEquals(3, animation.frames.size)
        assertEquals(540L, animation.cycleDurationMs)
        assertFalse(animation.loop)
        assertEquals(3, (animation.frames.last() as PetFrame.Atlas).columns)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyStripIsRejected() {
        stripFrames(123, 0)
    }
}
