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
