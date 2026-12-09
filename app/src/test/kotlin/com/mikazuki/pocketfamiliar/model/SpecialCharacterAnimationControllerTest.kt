package com.mikazuki.pocketfamiliar.model

import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.PetFrame
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import org.junit.Assert.assertEquals
import org.junit.Test

class SpecialCharacterAnimationControllerTest {

    @Test
    fun weightedIdleNeverSelectsOneShotAnimation() {
        val idle = PetAnimation(
            frames = listOf(PetFrame.AssetStrip("abby/idle.png", 0, 1)),
            frameDurationMs = 250L,
            loop = true,
        )
        val surprise = PetAnimation(
            frames = listOf(PetFrame.AssetStrip("abby/surprise.png", 0, 1)),
            frameDurationMs = 250L,
            loop = false,
        )
        val profile = SpecialCharacterProfile(
            id = "Abby",
            displayName = "Abby",
            frameWidth = 200,
            frameHeight = 200,
            animations = mapOf("idle" to idle, "surprise" to surprise),
            idleBehaviorWeights = mapOf("surprise" to 100f),
        )

        val selected = SpecialCharacterAnimationController(profile).animationForState(PetState.Idle)

        assertEquals(idle, selected)
    }
}
