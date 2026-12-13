package com.mikazuki.pocketfamiliar.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.mikazuki.pocketfamiliar.pet.behavior.PetState

class PetRegistryTest {
    @Test
    fun builtInRosterAndGalleryCategoriesIncludeSplitGolemAndChatGPTCloud() {
        val profiles = PetRegistry.all.filter { it.id != "custom_familiar" }

        assertEquals(
            setOf("pet", "pimon", "hsin", "abby", "red_bouncer", "sonic", "mono_pixel_test", "male_hero", "forest_fairy", "chatgpt_cloud", "split_golem"),
            profiles.map { it.id }.toSet(),
        )
        assertEquals(11, profiles.size)
        assertEquals(
            setOf("pet", "pimon", "hsin"),
            profiles.filter { it.galleryCategory == FamiliarGalleryCategory.COMPANION }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf("abby", "red_bouncer", "sonic", "forest_fairy", "chatgpt_cloud"),
            profiles.filter { it.galleryCategory == FamiliarGalleryCategory.SPECIAL_COMPANION }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf("mono_pixel_test", "male_hero", "split_golem"),
            profiles.filter { it.galleryCategory == FamiliarGalleryCategory.EXPERIMENTAL }.map { it.id }.toSet(),
        )
    }

    @Test
    fun sevenActionPacksUseNeutralFallbacksInsteadOfMislabelledReactions() {
        listOf("pet", "pimon", "hsin").forEach { id ->
            val profile = PetRegistry.getById(id)
            assertEquals(profile.idleAnim, profile.animationForState(PetState.Eating))
            assertEquals(profile.idleAnim, profile.animationForState(PetState.Grooming))
            assertEquals(profile.idleAnim, profile.animationForState(PetState.Recovering))
            assertEquals(profile.throwAnim, profile.animationForState(PetState.Thrown))
            assertTrue(MusicAnimationPlaylistFactory.create(profile, null).isEmpty())
        }
        assertEquals("pet", PetRegistry.getById("retired_character_id").id)
    }

    @Test
    fun onlyManifestDrivenCharactersRequireSpecialRuntime() {
        val specialIds = setOf("abby", "red_bouncer", "sonic", "male_hero", "forest_fairy", "chatgpt_cloud")
        PetRegistry.all.filter { it.id != "custom_familiar" }.forEach { profile ->
            assertEquals(profile.id, profile.id in specialIds, profile.usesSpecialCharacterRuntime)
        }
    }
}
