package com.mikazuki.pocketfamiliar.data

import com.mikazuki.pocketfamiliar.model.PetSettings
import com.mikazuki.pocketfamiliar.overlay.CharacterRestingSpots
import com.mikazuki.pocketfamiliar.overlay.SwingMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsNormalizationTest {
    private val knownIds = setOf("pet", "pimon", "sonic", "custom_familiar")

    @Test
    fun retainedCharacterIdsRemainValid() {
        assertEquals("sonic", normalizeSelectedPetId("sonic", knownIds))
        assertEquals("custom_familiar", normalizeSelectedPetId("custom_familiar", knownIds))
    }

    @Test
    fun hapticFeedbackIsEnabledByDefault() {
        assertTrue(PetSettings().hapticFeedbackEnabled)
    }

    @Test
    fun originalFavoritePerchesArePreservedAndBuiltInsAreDistinct() {
        assertEquals(0f, CharacterRestingSpots.preferredFraction("pet"), 0f)
        assertEquals(0.5f, CharacterRestingSpots.preferredFraction("pimon"), 0f)
        assertEquals(1f, CharacterRestingSpots.preferredFraction("hsin"), 0f)
        val ids = listOf("pet","pimon","hsin","abby","red_bouncer","sonic","forest_fairy","chatgpt_cloud","mono_pixel_test","male_hero","split_golem")
        val fractions = ids.map(CharacterRestingSpots::preferredFraction)
        assertEquals(ids.size, fractions.toSet().size)
        assertTrue(fractions.all { it in 0f..1f })
    }

    @Test
    fun onlyCharactersWithAuthoredSwingStripsAreSwingCompatible() {
        listOf("abby", "forest_fairy", "sonic").forEach {
            assertNotNull("$it has an authored swing strip", SwingMotion.profileFor(it))
        }
        listOf("pet", "pimon", "hsin", "red_bouncer", "chatgpt_cloud", "male_hero", "mono_pixel_test", "split_golem").forEach {
            assertNull("$it must not be assigned a generic swing", SwingMotion.profileFor(it))
        }
    }

    @Test
    fun retiredAndUnknownIdsNormalizeToPet() {
        assertEquals("pet", normalizeSelectedPetId("emi", knownIds))
        assertEquals("pet", normalizeSelectedPetId("blue_haired_girl", knownIds))
        assertEquals("pet", normalizeSelectedPetId("not_a_character", knownIds))
        assertEquals("pet", normalizeSelectedPetId("default", knownIds))
    }
}
