package com.mikazuki.pocketfamiliar.model

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpecialCharacterRepositoryInstrumentedTest {
    @Test
    fun everyRetainedSpecialCharacterManifestLoadsItsIdleAnimation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val ids = listOf("abby", "red_bouncer", "sonic", "male_hero", "forest_fairy", "chatgpt_cloud")
        ids.forEach { id ->
            val profile = SpecialCharacterRepository.load(context, id)
            assertNotNull("Manifest should load for $id", profile)
            val loaded = profile!!
            assertTrue("$id must provide idle", loaded.animations.containsKey("idle"))
            assertTrue("$id must have positive frame dimensions", loaded.frameWidth > 0 && loaded.frameHeight > 0)
            loaded.animations.forEach { (category, animation) ->
                assertTrue("$id/$category must contain frames", animation.frames.isNotEmpty())
                assertTrue("$id/$category must have a positive frame duration", animation.frameDurationMs > 0L)
            }
            assertTrue("$id has an idle weight for a missing category", loaded.idleBehaviorWeights.keys.all(loaded.animations::containsKey))
            assertTrue("$id has a music category missing from its manifest", loaded.musicAnimationOrder.all(loaded.animations::containsKey))
            assertTrue("$id has a music role for a missing category", loaded.musicAnimationRoles.keys.all(loaded.animations::containsKey))
            assertEquals("$id high-jump opt-in must remain character-specific", id in setOf("sonic", "red_bouncer"), loaded.autonomousHighJumpEnabled)
        }

        assertEquals(30, SpecialCharacterRepository.load(context, "sonic")!!.animations.size)
        val forestFairy = SpecialCharacterRepository.load(context, "forest_fairy")!!
        assertEquals(30, forestFairy.animations.size)
        assertEquals(194, forestFairy.animations.values.sumOf { it.frames.size })
        assertEquals(30, SpecialCharacterRepository.load(context, "abby")!!.animations.size)
        val chatgptCloud = SpecialCharacterRepository.load(context, "chatgpt_cloud")!!
        assertEquals(30, chatgptCloud.animations.size)
        assertEquals(194, chatgptCloud.animations.values.sumOf { it.frames.size })
    }


    @Test
    fun sonicManifestContainsEveryRequiredInteractionAndAmbientCategory() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sonic = SpecialCharacterRepository.load(context, "sonic")!!
        val required = setOf(
            "idle_variation", "wake_up", "angry", "surprise", "shy", "wave", "laugh",
            "confused", "swing", "drink", "push", "interact", "special_ability",
            "climb_idle", "ceiling_crawl",
        )

        assertTrue("Sonic manifest is missing required categories: ${required - sonic.animations.keys}", sonic.animations.keys.containsAll(required))
        assertEquals(30, sonic.animations.size)
        assertEquals(240, sonic.animations.values.sumOf { it.frames.size })
    }

    @Test
    fun missingSpecialPackReturnsNullInsteadOfAProfileFallback() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertNull(SpecialCharacterRepository.load(context, "missing_character_pack"))
    }
}
