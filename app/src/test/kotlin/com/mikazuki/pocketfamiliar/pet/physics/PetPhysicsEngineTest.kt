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
    fun thrownFamiliarFollowsAStableGravityArc() {
        val engine = PetPhysicsEngine().apply {
            screenWidth = 1_000
            screenHeight = 2_000
            petWidth = 100
            petHeight = 100
            x = 400f
            y = 400f
            profile = FamiliarPhysicsProfile(mass = 1f, gravityScale = 1f, airDrag = 0f)
        }

        engine.onThrown(500f, -200f)
        engine.update(PetState.Thrown, 0.1f, 80f)

        assertEquals(450f, engine.x, 0.001f)
        assertEquals(394f, engine.y, 0.001f)
        assertEquals(-60f, engine.velocityY, 0.001f)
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
    fun thrownFamiliarBouncesDownwardWhenItHitsTheCeiling() {
        val engine = PetPhysicsEngine().apply {
            screenWidth = 500
            screenHeight = 800
            petWidth = 100
            petHeight = 100
            x = 200f
            y = 20f
            profile = FamiliarPhysicsProfile(airDrag = 0f, gravityScale = 0f, restitution = 0.5f)
        }
        engine.velocityY = -500f

        engine.update(PetState.Thrown, 0.1f, 80f)

        assertEquals(0f, engine.y, 0.001f)
        assertEquals(250f, engine.velocityY, 0.001f)
    }

    @Test
    fun ceilingBounceWorksWhenGravityIsInverted() {
        val engine = PetPhysicsEngine().apply {
            screenWidth = 500
            screenHeight = 800
            petWidth = 100
            petHeight = 100
            x = 200f
            y = 680f
            gravityDirection = -1f
            profile = FamiliarPhysicsProfile(airDrag = 0f, gravityScale = 0f, restitution = 0.5f)
        }
        engine.velocityY = 500f

        engine.update(PetState.Thrown, 0.1f, 80f)

        assertEquals(700f, engine.y, 0.001f)
        assertEquals(-250f, engine.velocityY, 0.001f)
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
    @Test
    fun reachingCeilingTransitionsIntoCrossScreenCrawl() {
        val engine = PetPhysicsEngine().apply {
            screenWidth = 500
            screenHeight = 500
            petWidth = 100
            petHeight = 100
            x = 0f
            y = 10f
        }

        val climbTransition = engine.update(PetState.ClimbLeft, 0.1f, 80f)
        assertEquals(ForcedTransition.CeilingCrawlRight, climbTransition)
        assertEquals(0f, engine.y, 0.001f)

        val crawlTransition = engine.update(PetState.CeilingCrawlRight, 4f, 100f)
        assertEquals(ForcedTransition.JumpOff, crawlTransition)
        assertEquals(400f, engine.x, 0.001f)
    }

    @Test
    fun ceilingCrawlFromRightWallTravelsLeftWithoutOvershooting() {
        val engine = PetPhysicsEngine().apply {
            screenWidth = 500
            screenHeight = 500
            petWidth = 100
            petHeight = 100
            x = 400f
            y = 0f
        }

        val transition = engine.update(PetState.CeilingCrawlLeft, 8f, 100f)

        assertEquals(ForcedTransition.JumpOff, transition)
        assertEquals(0f, engine.x, 0.001f)
        assertEquals(0f, engine.y, 0.001f)
    }

    @Test
    fun ceilingAndClimbingRespectSafeTopInset() {
        val engine = PetPhysicsEngine().apply {
            screenWidth=500; screenHeight=800; petWidth=100; petHeight=100
            topInsetPx=48; x=0f; y=60f
        }
        val transition=engine.update(PetState.ClimbLeft,0.2f,80f)
        assertEquals(ForcedTransition.CeilingCrawlRight,transition)
        assertEquals(48f,engine.y,0.001f)
        engine.update(PetState.CeilingCrawlRight,0.5f,100f)
        assertEquals(48f,engine.y,0.001f)
    }

    @Test
    fun oppositeSurfaceBounceStopsAtSafeTopInset() {
        val engine=PetPhysicsEngine().apply {
            screenWidth=500; screenHeight=800; petWidth=100; petHeight=100
            topInsetPx=48; x=200f; y=60f
            profile=FamiliarPhysicsProfile(airDrag=0f,gravityScale=0f,restitution=0.5f)
        }
        engine.velocityY=-500f
        engine.update(PetState.Thrown,0.1f,80f)
        assertEquals(48f,engine.y,0.001f)
        assertEquals(250f,engine.velocityY,0.001f)
    }

    @Test
    fun ceilingJumpOffMovesBackIntoVisibleScreen() {
        val engine = PetPhysicsEngine()

        engine.launchFromEdge(fromLeftWall = true)

        assertTrue(engine.velocityX > 0f)
        assertTrue(engine.velocityY > 0f)
    }

    @Test
    fun autonomousHighJumpLaunchesUpwardAndStartsFreshFlight() {
        val engine = PetPhysicsEngine().apply {
            screenHeight = 2_000
            petHeight = 128
            y = 1_872f
            velocityX = 300f
            velocityY = 0f
        }

        engine.launchHighJump(horizontalVelocity = -150f)

        assertEquals(-150f, engine.velocityX, 0.001f)
        val targetApexY = 2_000f * 0.5f - 128f * 0.5f
        val expectedRise = 1_872f - targetApexY
        val expectedLaunchSpeed = kotlin.math.sqrt(2f * 1_400f * expectedRise)
        assertEquals(-expectedLaunchSpeed, engine.velocityY, 0.01f)
        assertEquals(0f, engine.currentAirTimeSeconds, 0.001f)
        assertEquals(0, engine.wallBouncesThisFlight)

        engine.update(PetState.Jumping, 0.1f, 80f)

        assertTrue("High jump should move upward", engine.y < 1_872f)
        assertTrue("High jump should still be ascending", engine.velocityY < 0f)

        var apexTransition: ForcedTransition? = null
        repeat(40) {
            if (apexTransition == null) apexTransition = engine.update(PetState.Jumping, 0.03f, 80f)
        }
        assertEquals(ForcedTransition.BeginFalling, apexTransition)
        assertTrue("High jump should peak around the middle of the screen", engine.y in 850f..1_050f)
    }

}
