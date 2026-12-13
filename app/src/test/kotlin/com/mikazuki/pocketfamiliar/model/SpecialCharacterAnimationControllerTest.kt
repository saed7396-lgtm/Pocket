package com.mikazuki.pocketfamiliar.model

import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.PetFrame
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpecialCharacterAnimationControllerTest {

    @Test
    fun sevenActionManifestUsesOnlyItsOwnPhysicalActionMap() {
        val animations = listOf("idle", "walk", "run", "jump", "fall", "special_ability", "land")
            .associateWith { animation(it) }
        val controller = SpecialCharacterAnimationController(profile(animations))
        val expected = listOf(
            PetState.Idle to "idle",
            PetState.WalkLeft to "walk",
            PetState.RunRight to "run",
            PetState.Jumping to "jump",
            PetState.Falling to "fall",
            PetState.HardLanding to "land",
            PetState.Thrown to "special_ability",
            PetState.Held to "idle",
            PetState.Sleep to "idle",
            PetState.Happy to "idle",
            PetState.Music to "idle",
            PetState.Charging to "idle",
            PetState.LowBattery to "idle",
            PetState.ClimbLeft to "walk",
            PetState.CeilingCrawlRight to "walk",
        )

        expected.forEach { (state, category) ->
            assertEquals("Seven-action mapping mismatch for $state", animations.getValue(category), controller.animationForState(state))
        }
    }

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
            "idle", "idle_variation", "walk", "run", "sleep", "fall", "interact", "special_ability",
            "land", "eat", "drink", "confused", "curious", "happy", "dance", "play", "sit", "sad",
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
            PetState.Grooming to "idle_variation",
            PetState.Happy to "happy",
            PetState.Music to "dance",
            PetState.StepActivity to "play",
            PetState.Charging to "idle_variation",
            PetState.LowBattery to "sad",
            PetState.ClimbLeft to "climb",
            PetState.ClimbRight to "climb",
            PetState.CeilingCrawlLeft to "ceiling_crawl",
            PetState.CeilingCrawlRight to "ceiling_crawl",
            PetState.Jumping to "jump",
        )

        expected.forEach { (state, category) ->
            val selected = controller.animationForState(state)
            if (state == PetState.Eating) {
                assertEquals("Prefer the authored eat category when both are available", animations.getValue("eat"), selected)
            } else {
                assertEquals("Wrong animation category for $state", animations.getValue(category), selected)
            }
        }
    }



    @Test
    fun idleSelectionNeverUsesEmotionalSocialOrSeatedActionsWithoutContext() {
        val idle = animation("idle")
        val profile = profile(
            animations = mapOf(
                "idle" to idle,
                "happy" to animation("happy"),
                "sad" to animation("sad"),
                "wave" to animation("wave"),
                "curious" to animation("curious"),
                "sit" to animation("sit"),
            ),
            weights = mapOf(
                "happy" to 100f,
                "sad" to 100f,
                "wave" to 100f,
                "curious" to 100f,
                "sit" to 100f,
            ),
        )
        val controller = SpecialCharacterAnimationController(profile)
        repeat(100) {
            val selected = controller.animationForState(PetState.Idle)
            assertEquals(idle, selected)
        }
    }

    @Test
    fun anUnrecognizedManifestCategoryOptsIntoTheExtensibleStateMap() {
        val animations = listOf(
            "idle", "walk", "run", "jump", "fall", "special_ability", "land", "groom",
        ).associateWith { animation(it) }
        val controller = SpecialCharacterAnimationController(profile(animations))

        assertEquals(
            "A future category must not make the pack fall back to legacy seven-action behavior",
            animations.getValue("groom"),
            controller.animationForState(PetState.Grooming),
        )
    }

    @Test
    fun groomingPrefersDedicatedCategoryAndFallsBackToNeutralVariation() {
        val groom = animation("groom")
        val variation = animation("idle_variation")
        val dedicated = SpecialCharacterAnimationController(
            profile(mapOf("idle" to animation("idle"), "groom" to groom, "idle_variation" to variation)),
        )
        val fallback = SpecialCharacterAnimationController(
            profile(mapOf("idle" to animation("idle"), "idle_variation" to variation)),
        )

        assertEquals(groom, dedicated.animationForState(PetState.Grooming))
        assertEquals(variation, fallback.animationForState(PetState.Grooming))
    }

    @Test
    fun eatingStateUsesDrinkOnlyWhenEatIsUnavailable() {
        val drink = animation("drink")
        val controller = SpecialCharacterAnimationController(profile(mapOf("idle" to animation("idle"), "drink" to drink)))

        assertEquals(drink, controller.animationForState(PetState.Eating))
    }

    @Test
    fun playbackPreservesAuthoredLoopFlagUnlessExplicitlyOverridden() {
        val looping = animation("wave", loop = true)
        val oneShot = animation("surprise", loop = false)
        val controller = SpecialCharacterAnimationController(
            profile(mapOf("idle" to animation("idle"), "wave" to looping, "surprise" to oneShot)),
        )

        assertTrue(controller.animationForPlayback("wave")!!.loop)
        assertFalse(controller.animationForPlayback("surprise")!!.loop)
        assertFalse(controller.animationForPlayback("wave", loopOverride = false)!!.loop)
        assertTrue(controller.animationForPlayback("surprise", loopOverride = true)!!.loop)
    }

    @Test
    fun missingOptionalCategoryReturnsNullForSafeCallerFallback() {
        val controller = SpecialCharacterAnimationController(profile(mapOf("idle" to animation("idle"))))

        assertNull(controller.animationForPlayback("drink"))
        assertEquals(controller.animation("idle"), controller.animationForState(PetState.Idle))
    }


    @Test
    fun existingTouchInteractionsResolveToAppropriateOptionalCategories() {
        assertEquals(listOf("happy"), SpecialCharacterInteractionCategories.forInteraction(TouchInteraction.PET))
        assertEquals(listOf("curious"), SpecialCharacterInteractionCategories.forInteraction(TouchInteraction.TAP))
        assertEquals(listOf("wave"), SpecialCharacterInteractionCategories.forInteraction(TouchInteraction.DOUBLE_TAP))
        assertEquals(listOf("surprise"), SpecialCharacterInteractionCategories.forInteraction(TouchInteraction.BOOP))
        assertEquals(listOf("laugh"), SpecialCharacterInteractionCategories.forInteraction(TouchInteraction.TICKLE))
        assertEquals(listOf("special_ability"), SpecialCharacterInteractionCategories.forInteraction(TouchInteraction.THROW))
        assertEquals(listOf("special_ability"), SpecialCharacterInteractionCategories.forInteraction(TouchInteraction.JUGGLE))
        assertEquals(listOf("interact"), SpecialCharacterInteractionCategories.forInteraction(TouchInteraction.CATCH))
    }

    @Test
    fun abbyTouchGesturesCanReachAllAuthoredEmotionalAlternatives() {
        assertEquals(
            setOf("happy", "shy"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.PET).toSet(),
        )
        assertEquals(
            setOf("curious", "confused"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.TAP).toSet(),
        )
        assertEquals(
            setOf("surprise", "angry"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.BOOP).toSet(),
        )
        assertEquals(
            setOf("laugh", "angry"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.TICKLE).toSet(),
        )
    }

    @Test
    fun autonomousHighJumpIsEnabledOnlyForManifestOptedInCharacters() {
        val sonic = profile(emptyMap(), id = "sonic", autonomousHighJumpEnabled = true)
        val redBouncer = profile(emptyMap(), id = "red_bouncer", autonomousHighJumpEnabled = true)
        val abby = profile(emptyMap(), id = "abby")

        assertTrue(sonic.autonomousHighJumpEnabled)
        assertTrue(redBouncer.autonomousHighJumpEnabled)
        assertFalse(abby.autonomousHighJumpEnabled)
    }

    @Test
    fun sonicPhysicalStatesStayOnItsAuthoredMovementAndAbilityStrips() {
        val sonic = profile(
            animations = listOf(
                "idle", "walk", "run", "jump", "fall", "land",
                "special_ability", "climb", "ceiling_crawl", "confused",
            ).associateWith { animation(it) },
            id = "sonic",
        )
        val controller = SpecialCharacterAnimationController(sonic)

        val expected = listOf(
            PetState.WalkLeft to "walk",
            PetState.RunRight to "run",
            PetState.Jumping to "jump",
            PetState.Falling to "fall",
            PetState.Thrown to "special_ability",
            PetState.HardLanding to "land",
            PetState.ClimbRight to "climb",
            PetState.CeilingCrawlLeft to "ceiling_crawl",
            PetState.Recovering to "confused",
        )
        expected.forEach { (state, category) ->
            assertEquals(
                "Sonic must use its own $category strip for $state",
                sonic.animations.getValue(category),
                controller.animationForState(state),
            )
        }
    }

    @Test
    fun sonicTouchRoutingUsesOnlyCategoriesPresentInItsManifest() {
        val sonic = profile(
            animations = listOf(
                "idle", "interact", "happy", "curious", "confused", "wave",
                "surprise", "angry", "laugh", "special_ability", "play",
            ).associateWith { animation(it) },
            id = "sonic",
        )

        assertEquals(
            setOf("happy", "curious", "interact"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.PET, sonic).toSet(),
        )
        assertEquals(
            setOf("curious", "confused", "interact"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.TAP, sonic).toSet(),
        )
        assertEquals(
            setOf("wave", "surprise", "interact"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.DOUBLE_TAP, sonic).toSet(),
        )
        assertEquals(
            setOf("surprise", "angry", "interact"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.BOOP, sonic).toSet(),
        )
        assertEquals(
            setOf("laugh", "angry", "interact"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.TICKLE, sonic).toSet(),
        )
        assertEquals(
            setOf("special_ability", "interact"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.THROW, sonic).toSet(),
        )
        assertEquals(
            setOf("special_ability", "play", "interact"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.JUGGLE, sonic).toSet(),
        )
        assertEquals(
            setOf("interact", "happy"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.CATCH, sonic).toSet(),
        )
    }

    @Test
    fun chatgptCloudTouchRoutingUsesItsExpressiveCloudAnimations() {
        val cloud = profile(
            animations = listOf(
                "idle", "pet", "happy", "curious", "confused", "wave", "shy",
                "surprise", "bounce", "tickle", "laugh", "special_ability", "play", "interact",
            ).associateWith { animation(it) },
            id = "chatgpt_cloud",
        )
        assertEquals(setOf("pet", "happy"), SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.PET, cloud).toSet())
        assertEquals(setOf("curious", "confused"), SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.TAP, cloud).toSet())
        assertEquals(setOf("wave", "shy"), SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.DOUBLE_TAP, cloud).toSet())
        assertEquals(setOf("surprise", "bounce"), SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.BOOP, cloud).toSet())
        assertEquals(setOf("tickle", "laugh"), SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.TICKLE, cloud).toSet())
        assertEquals(setOf("bounce", "play"), SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.JUGGLE, cloud).toSet())
    }

    @Test
    fun sonicAndRedBouncerUseConfusedRecoveryOnlyWhenTheirManifestProvidesIt() {
        val sonic = profile(
            animations = listOf("idle", "confused").associateWith { animation(it) },
            id = "sonic",
        )
        val redBouncerWithoutConfused = profile(
            animations = listOf("idle", "land").associateWith { animation(it) },
            id = "red_bouncer",
        )
        val generic = profile(
            animations = listOf("idle", "confused").associateWith { animation(it) },
        )

        assertEquals(
            sonic.animations.getValue("confused"),
            SpecialCharacterAnimationController(sonic).animationForState(PetState.Recovering),
        )
        assertEquals(
            redBouncerWithoutConfused.animations.getValue("idle"),
            SpecialCharacterAnimationController(redBouncerWithoutConfused).animationForState(PetState.Recovering),
        )
        assertEquals(
            generic.animations.getValue("idle"),
            SpecialCharacterAnimationController(generic).animationForState(PetState.Recovering),
        )
    }

    @Test
    fun redBouncerTouchRoutingUsesTheCompleteHdAnimationSet() {
        val redBouncer = profile(
            animations = listOf(
                "idle", "interaction", "happy", "throw", "bounce", "surprised",
                "hit", "hit_bounce", "roll",
            ).associateWith { animation(it) },
            id = "red_bouncer",
        )

        assertEquals(
            setOf("happy", "interaction"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.PET, redBouncer).toSet(),
        )
        assertEquals(
            setOf("hit", "happy"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.TICKLE, redBouncer).toSet(),
        )
        assertEquals(
            setOf("surprised", "hit_bounce"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.BOOP, redBouncer).toSet(),
        )
        assertEquals(
            setOf("hit_bounce", "bounce"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.JUGGLE, redBouncer).toSet(),
        )
        assertEquals(
            setOf("throw"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.THROW, redBouncer).toSet(),
        )
        assertEquals(
            setOf("roll", "bounce"),
            SpecialCharacterInteractionCategories.candidatesForInteraction(TouchInteraction.DOUBLE_TAP, redBouncer).toSet(),
        )
    }

    @Test
    fun redBouncerPhysicalStatesUseItsAuthoredBallMovementAndRecoveryAnimations() {
        val redBouncer = profile(
            animations = listOf(
                "idle", "bounce", "throw", "hit", "hit_bounce", "fall",
                "fall_hit_bounce", "roll", "sleep", "happy", "surprised", "interaction",
            ).associateWith { animation(it) },
            id = "red_bouncer",
        )
        val controller = SpecialCharacterAnimationController(redBouncer)

        val expected = listOf(
            PetState.WalkLeft to "bounce",
            PetState.RunRight to "bounce",
            PetState.Jumping to "bounce",
            PetState.Falling to "fall",
            PetState.Thrown to "throw",
            PetState.HardLanding to "idle",
            PetState.ClimbRight to "bounce",
            PetState.CeilingCrawlLeft to "bounce",
            PetState.Recovering to "idle",
        )
        expected.forEach { (state, category) ->
            assertEquals(
                "Red Bouncer must use its own $category animation for $state",
                redBouncer.animations.getValue(category),
                controller.animationForState(state),
            )
        }
    }

    @Test
    fun weightedIdleSelectionDoesNotRepeatTheSameNeutralPoseBackToBack() {
        val idle = animation("idle")
        val variation = animation("idle_variation")
        val controller = SpecialCharacterAnimationController(
            profile(
                mapOf("idle" to idle, "idle_variation" to variation),
                mapOf("idle" to 0.56f, "idle_variation" to 0.18f),
            ),
        )

        var previous: PetAnimation? = null
        repeat(20) {
            val selected = controller.animationForState(PetState.Idle)
            if (previous != null) assertNotEquals(previous, selected)
            previous = selected
        }
    }

    @Test
    fun wakeUpPlaybackIsExplicitlyOneShotEvenIfManifestDefaultsToLooping() {
        val controller = SpecialCharacterAnimationController(
            profile(mapOf("idle" to animation("idle"), "wake_up" to animation("wake_up", loop = true))),
        )

        assertTrue(controller.animationForPlayback("wake_up")!!.loop)
        assertFalse(controller.animationForPlayback("wake_up", loopOverride = false)!!.loop)
    }

    private fun animation(category: String, loop: Boolean = true) = PetAnimation(
        frames = listOf(PetFrame.AssetStrip("test/$category.png", 0, 1)),
        frameDurationMs = 250L,
        loop = loop,
    )

    private fun profile(
        animations: Map<String, PetAnimation>,
        weights: Map<String, Float> = emptyMap(),
        id: String = "test",
        autonomousHighJumpEnabled: Boolean = false,
    ) = SpecialCharacterProfile(
        id = id,
        displayName = "Test",
        frameWidth = 200,
        frameHeight = 200,
        animations = animations,
        idleBehaviorWeights = weights,
        autonomousHighJumpEnabled = autonomousHighJumpEnabled,
    )
}
