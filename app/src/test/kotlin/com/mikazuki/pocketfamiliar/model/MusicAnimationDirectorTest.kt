package com.mikazuki.pocketfamiliar.model

import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.PetFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicAnimationDirectorTest {
    private val director = MusicAnimationDirector()
    private val abby = listOf(MusicAnimationCue("dance", 1_000L), MusicAnimationCue("wave", 1_200L))
    private val red = listOf(MusicAnimationCue("play", 900L), MusicAnimationCue("laugh", 1_400L))

    @Test fun advancesInOrderAndWraps() {
        assertEquals("dance", director.next("abby", abby)?.category)
        assertEquals("wave", director.next("abby", abby)?.category)
        assertEquals("dance", director.next("abby", abby)?.category)
    }

    @Test fun charactersKeepIndependentCursors() {
        assertEquals("dance", director.next("abby", abby)?.category)
        assertEquals("play", director.next("red_bouncer", red)?.category)
        assertEquals("wave", director.next("abby", abby)?.category)
        assertEquals("laugh", director.next("red_bouncer", red)?.category)
    }

    @Test fun emptyPlaylistReturnsNull() {
        assertNull(director.next("pet", emptyList()))
    }

    @Test fun specialPlaylistUsesAvailableCategoriesInAuthoredOrder() {
        val animation = PetAnimation(listOf(PetFrame.AssetStrip("test.png", 0, 1)), 200L)
        val special = SpecialCharacterProfile(
            id = "Abby", displayName = "Abby", frameWidth = 200, frameHeight = 200,
            animations = mapOf("dance" to animation, "wave" to animation, "interact" to animation),
            idleBehaviorWeights = emptyMap(),
        )
        val playlist = MusicAnimationPlaylistFactory.create(PetRegistry.getById("abby"), special)
        assertEquals(listOf("dance", "wave", "interact"), playlist.map { it.category })
    }
}
