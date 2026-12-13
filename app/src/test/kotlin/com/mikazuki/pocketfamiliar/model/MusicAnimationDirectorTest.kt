package com.mikazuki.pocketfamiliar.model

import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.PetFrame
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MusicAnimationDirectorTest {
    private val director = MusicAnimationDirector(Random(7))
    private val phrase = listOf(
        MusicAnimationCue("dance", 1_000L, MusicAnimationRole.GROOVE),
        MusicAnimationCue("swing", 1_200L, MusicAnimationRole.GROOVE),
        MusicAnimationCue("wave", 800L, MusicAnimationRole.ACCENT),
        MusicAnimationCue("laugh", 900L, MusicAnimationRole.PLAYFUL),
    )

    @Test fun createsGroovePhraseThenExpressiveAccentAndBreath() {
        val first = director.peek("abby", phrase)!!
        assertEquals(MusicAnimationRole.GROOVE, first.role)
        assertEquals(first, director.peek("abby", phrase))
        assertTrue(first.pauseAfterMs in 220L..360L)
        assertEquals(false, first.endsPhrase)
        director.advance("abby", phrase)

        val second = director.peek("abby", phrase)!!
        assertEquals(MusicAnimationRole.GROOVE, second.role)
        assertTrue(second.pauseAfterMs in 220L..360L)
        assertEquals(false, second.endsPhrase)
        director.advance("abby", phrase)

        val accent = director.peek("abby", phrase)!!
        assertNotEquals(MusicAnimationRole.GROOVE, accent.role)
        assertTrue(accent.pauseAfterMs in 550L..1_000L)
        assertEquals(true, accent.endsPhrase)
        director.advance("abby", phrase)

        assertEquals(3, director.currentIndex("abby"))
        assertEquals(MusicAnimationRole.GROOVE, director.peek("abby", phrase)!!.role)
    }

    @Test fun charactersKeepIndependentPerformanceState() {
        val first = director.peek("abby", phrase)!!
        director.advance("abby", phrase)
        val other = director.peek("red_bouncer", phrase)!!
        assertEquals(first.role, other.role)
        assertEquals(1, director.currentIndex("abby"))
        assertEquals(0, director.currentIndex("red_bouncer"))
    }

    @Test fun failedOverlayCanRetrySameCueWithoutAdvancing() {
        val first = director.peek("abby", phrase)
        assertEquals(first, director.peek("abby", phrase))
        assertEquals(0, director.currentIndex("abby"))
    }

    @Test fun avoidsImmediateCategoryRepeatsWhenAlternativesExist() {
        val options = listOf(
            MusicAnimationCue("dance", 1_000L, MusicAnimationRole.GROOVE),
            MusicAnimationCue("swing", 1_000L, MusicAnimationRole.GROOVE),
            MusicAnimationCue("play", 1_000L, MusicAnimationRole.GROOVE),
            MusicAnimationCue("wave", 1_000L, MusicAnimationRole.ACCENT),
        )
        var previous: String? = null
        repeat(20) {
            val next = director.peek("variety", options)!!
            if (previous != null) assertNotEquals(previous, next.category)
            previous = next.category
            director.advance("variety", options)
        }
    }

    @Test fun singleGrooveAnimationDoesNotRepeatBeforeAccent() {
        val singleGroove = listOf(
            MusicAnimationCue("dance", 1_000L, MusicAnimationRole.GROOVE),
            MusicAnimationCue("wave", 800L, MusicAnimationRole.ACCENT),
        )
        val oneGrooveDirector = MusicAnimationDirector(Random(4))
        val groove = oneGrooveDirector.peek("single", singleGroove)!!
        oneGrooveDirector.advance("single", singleGroove)
        val accent = oneGrooveDirector.peek("single", singleGroove)!!
        assertEquals(MusicAnimationRole.ACCENT, accent.role)
        assertTrue(accent.pauseAfterMs > 0L)
        assertTrue(groove.durationMs >= 1_000L)
    }

    @Test fun grooveOnlyCharacterDoesNotRepeatAnActionAsAFakeAccent() {
        val grooveOnly = listOf(
            MusicAnimationCue("dance", 1_000L, MusicAnimationRole.GROOVE),
        )
        val grooveOnlyDirector = MusicAnimationDirector(Random(5))
        val cue = grooveOnlyDirector.peek("groove_only", grooveOnly)!!
        assertEquals("dance", cue.category)
        assertTrue(cue.pauseAfterMs > 0L)
    }

    @Test fun calmStyleUsesShorterPhraseAndLongerBreath() {
        val calm = MusicAnimationDirector(Random(2))
        val first = calm.peek("calm", phrase, MusicPerformanceStyle.CALM)!!
        calm.advance("calm", phrase)
        val accent = calm.peek("calm", phrase, MusicPerformanceStyle.CALM)!!
        assertNotEquals(MusicAnimationRole.GROOVE, accent.role)
        assertTrue(accent.pauseAfterMs in 900L..1_500L)
        assertEquals(true, accent.endsPhrase)
    }

    @Test fun futureSpecialCharacterGetsDefaultRolesWithoutIdRegistration() {
        val animation = PetAnimation(listOf(PetFrame.AssetStrip("test.png", 0, 1)), 200L)
        val special = SpecialCharacterProfile(
            id = "brand_new_character", displayName = "New", frameWidth = 200, frameHeight = 200,
            animations = mapOf("happy" to animation, "dance" to animation, "wave" to animation),
            idleBehaviorWeights = emptyMap(),
        )
        val playlist = MusicAnimationPlaylistFactory.create(PetRegistry.getById("pet"), special)
        assertEquals(listOf("dance"), playlist.map { it.category })
        assertEquals(MusicAnimationRole.GROOVE, playlist.first().role)
    }

    @Test fun manifestRolesOverrideAutomaticCategoryRoles() {
        val animation = PetAnimation(listOf(PetFrame.AssetStrip("test.png", 0, 1)), 200L)
        val special = SpecialCharacterProfile(
            id = "custom", displayName = "Custom", frameWidth = 200, frameHeight = 200,
            animations = mapOf("bounce" to animation, "play" to animation),
            idleBehaviorWeights = emptyMap(),
            musicAnimationOrder = listOf("bounce", "play"),
            musicAnimationRoles = mapOf("play" to MusicAnimationRole.GROOVE),
        )
        val playlist = MusicAnimationPlaylistFactory.create(PetRegistry.getById("pet"), special)
        assertEquals(listOf("bounce", "play"), playlist.map { it.category })
        assertEquals(MusicAnimationRole.GROOVE, playlist[0].role)
        assertEquals(MusicAnimationRole.GROOVE, playlist[1].role)
    }

    @Test fun musicFactoryExcludesEnvironmentalAndEmotionalActions() {
        val animation = PetAnimation(listOf(PetFrame.AssetStrip("test.png", 0, 1)), 200L)
        val special = SpecialCharacterProfile(
            id = "context_test", displayName = "Context", frameWidth = 200, frameHeight = 200,
            animations = listOf("swing", "sad", "happy", "dance", "play", "wave")
                .associateWith { animation },
            idleBehaviorWeights = emptyMap(),
            musicAnimationOrder = listOf("swing", "sad", "happy", "dance", "play", "wave"),
        )
        val playlist = MusicAnimationPlaylistFactory.create(PetRegistry.getById("pet"), special)
        assertEquals(listOf("dance", "play"), playlist.map { it.category })
    }

    @Test fun redBouncerPrefersItsBounceStripForMusicAndFallsBackWhenAbsent() {
        val animation = PetAnimation(listOf(PetFrame.AssetStrip("test.png", 0, 1)), 200L)
        val redBouncer = SpecialCharacterProfile(
            id = "red_bouncer", displayName = "Red Bouncer", frameWidth = 200, frameHeight = 200,
            animations = listOf("idle", "bounce", "play", "dance").associateWith { animation },
            idleBehaviorWeights = emptyMap(),
            musicAnimationOrder = listOf("dance", "play"),
        )
        val withoutBounce = redBouncer.copy(
            animations = mapOf("idle" to animation, "play" to animation, "dance" to animation),
        )
        val generic = redBouncer.copy(id = "another_character")

        assertEquals(
            listOf("bounce", "play", "dance"),
            MusicAnimationPlaylistFactory.create(PetRegistry.getById("pet"), redBouncer).map { it.category },
        )
        assertEquals(
            listOf("play", "dance"),
            MusicAnimationPlaylistFactory.create(PetRegistry.getById("pet"), withoutBounce).map { it.category },
        )
        assertEquals(
            listOf("dance", "play"),
            MusicAnimationPlaylistFactory.create(PetRegistry.getById("pet"), generic).map { it.category },
        )
    }

    @Test fun emptyPlaylistReturnsNull() {
        assertNull(director.next("pet", emptyList()))
    }

    @Test fun builtInPlaylistUsesProfileOrderWithoutDirectorChanges() {
        val profile = PetRegistry.getById("blue_haired_girl").copy(
            musicAnimationOrder = listOf("happy", "dance", "not_a_real_category"),
        )
        val playlist = MusicAnimationPlaylistFactory.create(profile, null)
        assertEquals(listOf("dance"), playlist.map { it.category })
    }

    @Test fun specialPlaylistUsesAvailableCategoriesInAuthoredOrder() {
        val animation = PetAnimation(listOf(PetFrame.AssetStrip("test.png", 0, 1)), 200L)
        val special = SpecialCharacterProfile(
            id = "Abby", displayName = "Abby", frameWidth = 200, frameHeight = 200,
            animations = mapOf("dance" to animation, "wave" to animation, "interact" to animation),
            idleBehaviorWeights = emptyMap(),
            musicAnimationOrder = listOf("wave", "dance", "interact"),
        )
        val playlist = MusicAnimationPlaylistFactory.create(PetRegistry.getById("future_character"), special)
        assertEquals(listOf("dance"), playlist.map { it.category })
    }
}
