package com.mikazuki.pocketfamiliar.pet.physics

import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PetPhysicsEngineTest {

    @Test
    fun thrownVelocityIsMassScaledAndCapped() {
        val engine = PetPhysicsEngine().apply {
            profile = FamiliarPhysicsProfile(mass = 2f, maxThrowSpeed = 100f)
        }

        engine.onThrown(1_000f, 1_000f)

        assertEquals(100f, kotlin.math.hypot(engine.velocityX, engine.velocityY), 0.01f)
        assertTrue(engine.currentAirTimeSeconds == 0f)
        assertEquals(0, engine.wallBouncesThisFlight)
    }

    @Test
    fun airborneFamiliarBouncesOffScreenEdge() {
        val engine = PetPhysicsEngine().apply {
            screenWidth = 1_080
            petWidth = 128
            x = 950f
            y = 300f
            velocityX = 500f
            velocityY = 0f
            profile = FamiliarPhysicsProfile(airDrag = 0f, gravityScale = 0f)
        }

        engine.update(PetState.Falling, 0.1f, 80f)

        assertEquals(952f, engine.x, 0.001f)
        assertTrue(engine.velocityX < 0f)
        assertEquals(1, engine.wallBouncesThisFlight)
    }

    @Test
    fun screenResizeKeepsFamiliarInsideVisibleBounds() {
        val engine = PetPhysicsEngine().apply {
            x = 900f
            y = 1_700f
            screenWidth = 1_080
            screenHeight = 1_920
            petWidth = 128
            petHeight = 128
        }

        engine.onScreenSizeChanged(720, 1_280, 48)

        assertEquals(592f, engine.x, 0.001f)
        assertEquals(1_104f, engine.y, 0.001f)
    }
}
