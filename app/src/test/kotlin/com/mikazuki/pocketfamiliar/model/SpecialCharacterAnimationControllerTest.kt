package com.mikazuki.pocketfamiliar.model

import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.PetFrame
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import org.junit.Assert.assertEquals
import org.junit.Test

class SpecialCharacterAnimationControllerTest {

    @Test
    fun weightedIdleNeverSelectsOneShotAnimation() {
        val idle = animation("idle")
        val surprise = animation("surprise", loop = false)
        val profile = profile(
            animations = mapOf("idle" to idle, "surprise" to surprise),
            weights = mapOf("surprise" to 100f),
        )

        val selected = SpecialCharacterAnimationController(profile).animationForState(PetState.Idle)

        assertEquals(idle, selected)
    }

    @Test
    fun everyGameplayStateUsesItsDedicatedSpecialCharacterCategory() {
        val categories = listOf(
            "idle", "walk", "run", "sleep", "fall", "interact", "special_ability",
            "land", "eat", "curious", "happy", "dance", "play", "sit", "sad",
            "climb", "ceiling_crawl", "jump",
        )
        val animations = categories.associateWith { category -> animation(category) }
        val controller = SpecialCharacterAnimationController(profile(animations))

        val expected = listOf(
            PetState.Idle to "idle",
            PetState.WalkLeft to "walk",
            PetState.WalkRight to "walk",
            PetState.RunLeft to "run",
            PetState.RunRight to "run",
            PetState.Sleep to "sleep",
            PetState.DeepSleep to "sleep",
            PetState.Falling to "fall",
            PetState.Held to "interact",
            PetState.Thrown to "special_ability",
            PetState.HardLanding to "land",
            PetState.Recovering to "idle",
            PetState.Eating to "eat",
            PetState.Grooming to "curious",
            PetState.Happy to "happy",
            PetState.Music to "dance",
            PetState.StepActivity to "play",
            PetState.Charging to "sit",
            PetState.LowBattery to "sad",
            PetState.ClimbLeft to "climb",
            PetState.ClimbRight to "climb",
            PetState.CeilingCrawlLeft to "ceiling_crawl",
            PetState.CeilingCrawlRight to "ceiling_crawl",
            PetState.Jumping to "jump",
        )

        expected.forEach { (state, category) ->
            assertEquals("Wrong animation category for $state", animations.getValue(category), controller.animationForState(state))
        }
    }

    private fun animation(category: String, loop: Boolean = true) = PetAnimation(
        frames = listOf(PetFrame.AssetStrip("test/$category.png", 0, 1)),
        frameDurationMs = 250L,
        loop = loop,
    )

    private fun profile(
        animations: Map<String, PetAnimation>,
        weights: Map<String, Float> = emptyMap(),
    ) = SpecialCharacterProfile(
        id = "test",
        displayName = "Test",
        frameWidth = 200,
        frameHeight = 200,
        animations = animations,
        idleBehaviorWeights = weights,
    )
}
