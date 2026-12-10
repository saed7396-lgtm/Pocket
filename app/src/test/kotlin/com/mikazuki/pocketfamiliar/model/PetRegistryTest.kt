package com.mikazuki.pocketfamiliar.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PetRegistryTest {
    @Test
    fun builtInRosterAndGalleryCategoriesMatchTheRetainedNineCharacters() {
        val profiles = PetRegistry.all.filter { it.id != "custom_familiar" }

        assertEquals(
            setOf("pet", "pimon", "hsin", "blue_haired_girl", "abby", "red_bouncer", "sonic", "mono_pixel_test", "male_hero"),
            profiles.map { it.id }.toSet(),
        )
        assertEquals(9, profiles.size)
        assertEquals(
            setOf("pet", "pimon", "hsin", "blue_haired_girl"),
            profiles.filter { it.galleryCategory == FamiliarGalleryCategory.COMPANION }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf("abby", "red_bouncer", "sonic"),
            profiles.filter { it.galleryCategory == FamiliarGalleryCategory.SPECIAL_COMPANION }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf("mono_pixel_test", "male_hero"),
            profiles.filter { it.galleryCategory == FamiliarGalleryCategory.EXPERIMENTAL }.map { it.id }.toSet(),
        )
    }

    @Test
    fun onlyManifestDrivenCharactersRequireSpecialRuntime() {
        val specialIds = setOf("abby", "red_bouncer", "sonic", "male_hero")
        PetRegistry.all.filter { it.id != "custom_familiar" }.forEach { profile ->
            assertEquals(profile.id, profile.id in specialIds, profile.usesSpecialCharacterRuntime)
        }
    }
}
