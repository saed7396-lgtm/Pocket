package com.mikazuki.pocketfamiliar.model

import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.PetFrame
import org.junit.Assert.assertEquals
import org.junit.Test

class SpecialCharacterPlaybackEngineTest {
    private fun profile(order: List<String>) = SpecialCharacterProfile(
        id = "test",
        displayName = "Test",
        frameWidth = 200,
        frameHeight = 200,
        animations = order.associateWith {
            PetAnimation(listOf(PetFrame.Resource(1)))
        },
        idleBehaviorWeights = emptyMap(),
        playbackOrder = order,
    )

    @Test
    fun playlistVisitsEveryNonMovementAnimationInManifestOrder() {
        val engine = SpecialCharacterPlaybackEngine(
            profile(listOf("idle", "walk", "happy", "jump", "eat", "climb", "wave"))
        )

        assertEquals("idle", engine.currentCategory())
        engine.advance()
        assertEquals("happy", engine.currentCategory())
        engine.advance()
        assertEquals("eat", engine.currentCategory())
        engine.advance()
        assertEquals("wave", engine.currentCategory())
    }

    @Test
    fun builtInCharacterPlaylistIncludesUniqueActionsButLeavesMovementToPhysics() {
        fun anim(frameId: Int, loop: Boolean = true) =
            PetAnimation(listOf(PetFrame.Resource(frameId)), loop = loop)

        val idle = anim(1)
        val walk = anim(2)
        val run = anim(3)
        val jump = anim(4, loop = false)
        val fall = anim(5)
        val climb = anim(6)
        val sleep = anim(7)
        val special = anim(8, loop = false)
        val dash = anim(9, loop = false)
        val hurt = anim(10, loop = false)
        val builtIn = PetProfile(
            id = "test_built_in",
            displayName = "Test built-in",
            description = "test",
            previewResId = 1,
            idleAnim = idle,
            walkAnim = walk,
            runAnim = run,
            sleepAnim = sleep,
            fallAnim = fall,
            climbAnim = climb,
            jumpAnim = jump,
            throwAnim = dash,
            hardLandAnim = hurt,
            happyAnim = special,
            recoverAnim = idle,
            eatAnim = idle,
            groomAnim = idle,
            musicAnim = idle,
            stepAnim = run,
            chargingAnim = sleep,
            lowBatteryAnim = sleep,
            deepSleepAnim = sleep,
        )

        val engine = SpecialCharacterPlaybackEngine(builtIn)
        val categories = mutableListOf<String>()
        repeat(6) {
            categories += requireNotNull(engine.currentCategory())
            engine.advance()
        }

        assertEquals(
            listOf("idle", "sleep", "happy", "hold", "throw", "hard_land"),
            categories,
        )
    }

    @Test
    fun playlistWrapsAndEachCharacterHasAnIndependentCursor() {
        val first = SpecialCharacterPlaybackEngine(profile(listOf("idle", "happy")))
        val second = SpecialCharacterPlaybackEngine(profile(listOf("sit", "dance")))

        first.advance()
        assertEquals("happy", first.currentCategory())
        assertEquals("sit", second.currentCategory())

        first.advance()
        assertEquals("idle", first.currentCategory())
    }
}
