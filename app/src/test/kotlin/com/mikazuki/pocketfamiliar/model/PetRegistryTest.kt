package com.mikazuki.pocketfamiliar.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.mikazuki.pocketfamiliar.pet.behavior.PetState

class PetRegistryTest {
    @Test
    fun builtInRosterAndGalleryCategoriesIncludeForestFairy() {
        val profiles = PetRegistry.all.filter { it.id != "custom_familiar" }

        assertEquals(
            setOf("pet", "pimon", "hsin", "blue_haired_girl", "abby", "red_bouncer", "sonic", "mono_pixel_test", "male_hero", "forest_fairy"),
            profiles.map { it.id }.toSet(),
        )
        assertEquals(10, profiles.size)
        assertEquals(
            setOf("pet", "pimon", "hsin", "blue_haired_girl"),
            profiles.filter { it.galleryCategory == FamiliarGalleryCategory.COMPANION }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf("abby", "red_bouncer", "sonic", "forest_fairy"),
            profiles.filter { it.galleryCategory == FamiliarGalleryCategory.SPECIAL_COMPANION }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf("mono_pixel_test", "male_hero"),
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
        val blueGirl = PetRegistry.getById("blue_haired_girl")
        assertEquals(listOf("dance"), MusicAnimationPlaylistFactory.create(blueGirl, null).map { it.category })
    }

    @Test
    fun onlyManifestDrivenCharactersRequireSpecialRuntime() {
        val specialIds = setOf("abby", "red_bouncer", "sonic", "male_hero", "forest_fairy")
        PetRegistry.all.filter { it.id != "custom_familiar" }.forEach { profile ->
            assertEquals(profile.id, profile.id in specialIds, profile.usesSpecialCharacterRuntime)
        }
    }
}
