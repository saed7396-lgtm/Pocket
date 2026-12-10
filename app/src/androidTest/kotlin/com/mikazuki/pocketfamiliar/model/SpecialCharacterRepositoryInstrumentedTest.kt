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
        val ids = listOf("abby", "red_bouncer", "sonic", "male_hero")
        ids.forEach { id ->
            val profile = SpecialCharacterRepository.load(context, id)
            assertNotNull("Manifest should load for $id", profile)
            assertTrue("$id must provide idle", profile!!.animations.containsKey("idle"))
        }

        assertEquals(30, SpecialCharacterRepository.load(context, "sonic")!!.animations.size)
        assertEquals(30, SpecialCharacterRepository.load(context, "abby")!!.animations.size)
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
